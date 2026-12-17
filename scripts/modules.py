"""CIでビルドするモジュールをJSONの配列で出す."""

import argparse
import json
import pathlib
import re
import subprocess
import sys
from typing import NamedTuple

ROOT = pathlib.Path(__file__).resolve().parent.parent
RUNTIMES = ("Fabric", "Forge", "NeoForge")
MINECRAFT_VERSION = re.compile(r"[0-9]+(\.[0-9]+)+")


class ModuleError(Exception):
    """モジュールを決められない."""


class Module(NamedTuple):
    """ランタイムとMinecraftのバージョンの組."""

    runtime: str
    minecraft: str

    def __str__(self):
        return f"{self.runtime}:{self.minecraft}"

    @property
    def properties_path(self):
        return f"{self.runtime}/{self.minecraft}/gradle.properties"

    @property
    def number(self):
        return tuple(map(int, self.minecraft.split(".")))

    @property
    def order(self):
        return RUNTIMES.index(self.runtime), self.number


def parse_properties(text):
    pairs = (line.split("=", 1) for line in text.splitlines() if "=" in line and not line.lstrip().startswith("#"))
    return {key.strip(): value.strip() for key, value in pairs}


def read_properties(module):
    return parse_properties((ROOT / module.properties_path).read_text(encoding="utf-8"))


def module_at(properties_path):
    runtime, minecraft, _ = properties_path.split("/")
    if not MINECRAFT_VERSION.fullmatch(minecraft):
        raise ModuleError(f"Minecraftのバージョンの形でないディレクトリ: {runtime}/{minecraft!r}")
    return Module(runtime, minecraft)


def all_modules():
    files = [file for runtime in RUNTIMES for file in ROOT.glob(f"{runtime}/*/gradle.properties")]
    if not files:
        raise ModuleError("<ランタイム>/<バージョン>/gradle.properties が1つも無い")
    modules = (module_at(file.relative_to(ROOT).as_posix()) for file in files)
    return sorted(modules, key=lambda module: module.order)


def git(*arguments):
    result = subprocess.run(["git", *arguments], cwd=ROOT, capture_output=True, text=True, errors="surrogateescape")
    if result.returncode != 0:
        raise ModuleError(f"git {arguments[0]} が失敗した: {result.stderr.strip()}")
    return result.stdout


def changed_paths():
    base = git("merge-base", "origin/dev", "HEAD").strip()
    return git("diff", "--name-only", "--no-renames", "-z", base, "HEAD").split("\0")[:-1]


def is_document(path):
    return path.startswith("docs/") or path.endswith(".md")


def changed_modules():
    """devとの差から, ビルドし直すモジュールを選ぶ."""
    modules = all_modules()
    paths = {path for path in changed_paths() if not is_document(path)}
    if not paths:
        return []
    if paths <= {module.properties_path for module in modules}:
        return [module for module in modules if module.properties_path in paths]
    if all(path.startswith(".github/") for path in paths):
        return [module for module in modules if module.runtime == "Fabric"][-1:]
    return modules


def requirements(revision):
    """公開したjarの使い道を決めるもの. モジュールごとの最低のバージョンと, ベータ版でビルドしたか."""
    found = {}
    for path in git("ls-tree", "-r", "--name-only", "-z", revision, "--", *RUNTIMES).split("\0"):
        if re.fullmatch(r"[^/]+/[^/]+/gradle\.properties", path):
            properties = parse_properties(git("show", f"{revision}:{path}"))
            minimum = {key: value for key, value in properties.items() if key.endswith(".min")}
            beta = any(value.endswith("-beta") for key, value in properties.items() if key not in minimum)
            found[module_at(path)] = minimum, beta
    return found


def release_diff(base, head):
    """baseから公開したjarでは, headに足りなくなったモジュール."""
    old, new = requirements(base), requirements(head)
    if not new:
        raise ModuleError(f"{head} に <ランタイム>/<バージョン>/gradle.properties が1つも無い")
    changed = [module for module in old.keys() | new.keys() if old.get(module) != new.get(module)]
    return sorted(changed, key=lambda module: module.order)


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    scopes = parser.add_subparsers(metavar="範囲", required=True)
    scopes.add_parser("all", help="全てのモジュール").set_defaults(select=all_modules)
    scopes.add_parser("changed", help="origin/devとの差に関わるモジュール").set_defaults(select=changed_modules)
    scopes.add_parser("none", help="空").set_defaults(select=list)
    difference = scopes.add_parser("release-diff", help="公開済みのjarでは足りなくなったモジュール")
    difference.add_argument("base", help="公開済みのコミット. 例: origin/main")
    difference.add_argument("head", help="次に公開するコミット. 例: origin/dev")
    difference.set_defaults(select=release_diff)
    return parser.parse_args()


def main():
    arguments = vars(parse_arguments())
    select = arguments.pop("select")
    try:
        modules = select(**arguments)
    except ModuleError as error:
        sys.exit(f"エラー: {error}")
    print(json.dumps([str(module) for module in modules]))


if __name__ == "__main__":
    main()
