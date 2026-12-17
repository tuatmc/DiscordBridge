"""次に公開するバージョンと, リリースの本文を出す."""

import argparse
import re
import sys
from typing import NamedTuple

from modules import ROOT, ModuleError, all_modules, git, is_document, parse_properties, read_properties

NUMBER = r"(0|[1-9][0-9]*)"
VERSION = re.compile(rf"{NUMBER}\.{NUMBER}\.{NUMBER}")
UNRELEASED_DIRECTORIES = ("docs/", ".github/", "scripts/")
UNRELEASED_FILES = ("mise.toml", "renovate.json")
LOADERS = {
    "Fabric": {"fabric-loader": "Fabric Loader", "fabric-api": "Fabric API"},
    "Forge": {"forge": "Forge"},
    "NeoForge": {"neoforge": "NeoForge"},
}
BETA = " (ベータ版)"


class ReleaseError(Exception):
    """公開するものを決められない."""


class Version(NamedTuple):
    """Modのバージョン. 番号を数で比べる."""

    major: int
    minor: int
    patch: int

    def __str__(self):
        return f"{self.major}.{self.minor}.{self.patch}"

    @property
    def series(self):
        return self.major, self.minor

    def next_patch(self):
        return self._replace(patch=self.patch + 1)


def parse_version(text):
    match = VERSION.fullmatch(text)
    return Version(*map(int, match.groups())) if match else None


def lowest_version():
    text = parse_properties((ROOT / "gradle.properties").read_text(encoding="utf-8")).get("version", "")
    version = parse_version(text)
    if version is None:
        raise ReleaseError(f"gradle.properties の version が 数.数.数 の形でない: {text!r}")
    return version


def latest_version():
    """公開済みの一番大きいバージョン. v数.数.数 の形でないタグは無視する."""
    tags = git("for-each-ref", "--format=%(refname:strip=2)", "refs/tags/v*").splitlines()
    versions = {tag: parse_version(tag.removeprefix("v")) for tag in tags}
    ignored = [tag for tag, version in versions.items() if version is None]
    if ignored:
        print(f"v数.数.数 の形でないタグを無視した: {', '.join(ignored)}", file=sys.stderr)
    return max((version for version in versions.values() if version), default=None)


def is_released(path):
    return not (is_document(path) or path.startswith(UNRELEASED_DIRECTORIES) or path in UNRELEASED_FILES)


def changed_since(version):
    paths = git("diff", "--name-only", "--no-renames", "-z", f"refs/tags/v{version}", "HEAD").split("\0")[:-1]
    return any(map(is_released, paths))


def next_version():
    """次に公開するバージョン. 公開するものが無ければNone."""
    lowest, latest = lowest_version(), latest_version()
    if latest is None:
        return lowest
    if lowest < latest and lowest.series != latest.series:
        raise ReleaseError(f"gradle.properties の version ({lowest}) が公開済みの v{latest} より古い")
    if not changed_since(latest):
        return None
    return max(lowest, latest.next_patch())


def loader_versions(module, properties, suffix):
    versions = []
    for key, name in LOADERS[module.runtime].items():
        version = properties.get(key + suffix)
        if not version:
            raise ReleaseError(f"{module.properties_path} に {key}{suffix} が無い")
        versions.append(f"{name} {version.removeprefix(f'{module.minecraft}-')}")
    return versions


def table_row(module):
    properties = read_properties(module)
    minimum = loader_versions(module, properties, ".min")
    built = loader_versions(module, properties, "")
    beta = BETA if any(version.endswith("-beta") for version in built) else ""
    return f"| {module.runtime} | {module.minecraft} | {', '.join(minimum)} | {', '.join(built)}{beta} |"


def notes(version):
    """リリースの本文."""
    rows = [table_row(module) for module in all_modules()]
    lines = [
        "## 対応するバージョン",
        "",
        "| ランタイム | Minecraft | 対応するローダー (このバージョン以降) | ビルドしたバージョン |",
        "| --- | --- | --- | --- |",
        *rows,
        "",
        "## 使い方",
        "",
        f"- ランタイムとMinecraftに合うjar (`discordbridge-<ランタイム>-<Minecraft>-{version}.jar`) を1つ, "
        "サーバーの`mods`に入れる. サーバーだけに入れればよく, クライアントには要らない",
        "- Fabric版にはFabric APIも要る",
        "- Fabric版のjarはNight Config (LGPL-3.0) を含む. "
        "バージョンとソースの場所はjarの中の`licenses/night-config/NOTICE.txt`にある",
    ]
    if any(BETA in row for row in rows):
        lines.append("- 「ベータ版」の行は, ローダーがまだベータ版. 正式版が出たら公開し直す")
    return "\n".join(lines)


def version_argument(text):
    version = parse_version(text)
    if version is None:
        raise argparse.ArgumentTypeError(f"数.数.数 の形でない: {text!r}")
    return version


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(metavar="出すもの", required=True)
    version = commands.add_parser("version", help="次に公開するバージョン. 公開するものが無ければ空")
    version.set_defaults(output=lambda arguments: next_version() or "")
    body = commands.add_parser("notes", help="リリースの本文")
    body.add_argument("version", type=version_argument, help="例: 0.1.0")
    body.set_defaults(output=lambda arguments: notes(arguments.version))
    return parser.parse_args()


def main():
    arguments = parse_arguments()
    try:
        print(arguments.output(arguments))
    except (ReleaseError, ModuleError) as error:
        sys.exit(f"エラー: {error}")


if __name__ == "__main__":
    main()
