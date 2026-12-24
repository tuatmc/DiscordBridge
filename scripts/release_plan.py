"""Modのバージョンのリリースを, 作るか, どのjarを作り直して更新するかを決める."""

import enum
import json
import re
import subprocess
from typing import NamedTuple

from modules import ROOT, Module, affected, all_modules, git, parse_properties

NUMBER = r"(0|[1-9][0-9]*)"
VERSION = re.compile(rf"{NUMBER}\.{NUMBER}\.{NUMBER}")
RELEASE_FIELDS = "tagName,isDraft,isPrerelease,body,assets"
UPLOADED = "uploaded"
NEXT = "next-"
BUILT_FROM = "jarを作ったコミット: "
BUILT_FROM_LINE = re.compile(rf"{BUILT_FROM}([0-9a-f]{{40}})")


class ReleaseError(Exception):
    """リリースの計画を決められない."""


class Version(NamedTuple):
    """Modのバージョン. 番号を数で比べる."""

    major: int
    minor: int
    patch: int

    def __str__(self):
        return f"{self.major}.{self.minor}.{self.patch}"

    @property
    def is_development(self):
        """1.0.0より前の開発中のバージョン. リリースはPre-releaseにする."""
        return self.major == 0


class Action(enum.StrEnum):
    """リリースへの操作."""

    CREATE = "create"
    UPDATE = "update"
    NONE = "none"


class Asset(NamedTuple):
    """リリースの資産. digestは `sha256:<16進>` か空."""

    name: str
    state: str
    digest: str


class Release(NamedTuple):
    """公開済みのリリース."""

    tag: str
    body: str
    assets: list[Asset]
    prerelease: bool

    @property
    def jars(self):
        """前の実行の残り (`next-` とアップロードの途中のもの) を除いた資産."""
        return [asset for asset in self.assets if asset.state == UPLOADED and not asset.name.startswith(NEXT)]


class Plan(NamedTuple):
    """リリースをどう変えるか. commitは差を取った, jarを作ったコミット."""

    version: Version
    action: Action
    build: list[Module]
    keep: list[Asset]
    commit: str | None
    reason: str

    @property
    def tag(self):
        return f"v{self.version}"


def parse_version(text):
    match = VERSION.fullmatch(text)
    return Version(*map(int, match.groups())) if match else None


def mod_version():
    text = parse_properties((ROOT / "gradle.properties").read_text(encoding="utf-8")).get("version", "")
    version = parse_version(text)
    if version is None:
        raise ReleaseError(f"gradle.properties の version が 数.数.数 の形でない: {text!r}")
    return version


def tag_versions():
    """v数.数.数 の形のタグのバージョン. ほかの形のタグは無視する."""
    tags = git("for-each-ref", "--format=%(refname:strip=2)", "refs/tags/v*").splitlines()
    return sorted(filter(None, (parse_version(tag.removeprefix("v")) for tag in tags)))


def require_not_older(version):
    latest = max(tag_versions(), default=None)
    if latest and version < latest:
        raise ReleaseError(f"gradle.properties の version ({version}) が公開済みの v{latest} より古い")


def jar_prefix(version, module):
    """モジュールのjar名の前置き. 名前の残りの規則はGradleだけが決める."""
    return f"discordbridge-{version}-{module.runtime.lower()}-{module.minecraft}-"


def is_jar_of(name, version, module):
    return name.startswith(jar_prefix(version, module)) and name.endswith(".jar")


def jars_of(module, version, assets):
    return [asset for asset in assets if is_jar_of(asset.name, version, module)]


def gh_release_view(tag):
    """`gh release view` のJSON. リリースが無ければ "null"."""
    command = ["gh", "release", "view", tag, "--json", RELEASE_FIELDS]
    result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if result.returncode == 0:
        return result.stdout
    if "release not found" in result.stderr:
        return "null"
    raise ReleaseError(f"gh release view が失敗した: {result.stderr.strip()}")


def parse_release(data, tag):
    """`gh release view` のJSONを読む. 無いかdraftならNone."""
    if data is None or data["isDraft"]:
        return None
    if data["tagName"] != tag:
        raise ReleaseError(f"{tag} を読んだが {data['tagName']} だった")
    assets = [Asset(asset["name"], asset["state"], asset.get("digest") or "") for asset in data["assets"]]
    return Release(tag, data["body"], assets, data["isPrerelease"])


def read_release(tag, path=None):
    """公開済みのリリース. pathがあれば `gh release view` の代わりにそのJSONを読む."""
    text = path.read_text(encoding="utf-8") if path else gh_release_view(tag)
    return parse_release(json.loads(text), tag)


def built_commit(body):
    """本文の最後の行にある, jarを作ったコミット."""
    lines = body.strip().splitlines()
    match = BUILT_FROM_LINE.fullmatch(lines[-1].strip()) if lines else None
    return match.group(1) if match else None


def is_ancestor(commit):
    command = ["git", "merge-base", "--is-ancestor", commit, "HEAD"]
    return subprocess.run(command, cwd=ROOT, capture_output=True).returncode == 0


def usable_commit(release):
    """差を取れる, jarを作ったコミットと, 作り直すものの決め方."""
    commit = built_commit(release.body)
    if commit is None:
        return None, "本文にjarを作ったコミットが無いので, 全て作り直す"
    if not is_ancestor(commit):
        return None, f"jarを作ったコミット {commit[:7]} がHEADの祖先でないので, 全て作り直す"
    return commit, f"jarを作ったコミット {commit[:7]} からの差で作り直す"


def changed_modules(commit, modules):
    paths = git("diff", "--name-only", "--no-renames", "-z", commit, "HEAD").split("\0")[:-1]
    return affected(paths, modules).release


def update_plan(version, release, modules, changed, commit, reason):
    """changedは差で作り直すモジュールで, Noneなら全て. jarが1つでないモジュールも作り直す.

    Pre-releaseの印がバージョンと合わなければ, jarが変わらなくても更新する.
    """
    jars = {module: jars_of(module, version, release.jars) for module in modules}
    build = [module for module in modules if changed is None or module in changed or len(jars[module]) != 1]
    keep = [jars[module][0] for module in modules if module not in build]
    stale = len(keep) != len(release.assets) or release.prerelease != version.is_development
    action = Action.UPDATE if build or stale else Action.NONE
    return Plan(version, action, build, keep, commit, reason)


def make_plan(release, full=False):
    """releaseは今のModのバージョンの公開済みのリリースで, 無ければNone."""
    version, modules = mod_version(), all_modules()
    require_not_older(version)
    if release is None:
        return Plan(version, Action.CREATE, modules, [], None, f"v{version} のリリースが無いので, 新しく作る")
    commit, reason = usable_commit(release)
    if full:
        reason = "full なので, 全て作り直す"
    changed = changed_modules(commit, modules) if commit and not full else None
    return update_plan(version, release, modules, changed, commit, reason)


def plan_json(plan):
    data = plan._asdict() | {
        "tag": plan.tag,
        "prerelease": plan.version.is_development,
        "version": str(plan.version),
        "build": [str(module) for module in plan.build],
        "keep": [asset._asdict() for asset in plan.keep],
    }
    return json.dumps(data, ensure_ascii=False)


def plan_from_json(data):
    return Plan(
        parse_version(data["version"]),
        Action(data["action"]),
        [Module(*name.split(":")) for name in data["build"]],
        [Asset(**asset) for asset in data["keep"]],
        data["commit"],
        data["reason"],
    )
