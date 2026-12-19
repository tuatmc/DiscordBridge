"""CIでビルドするモジュールと, 変えたパスの分類をJSONで出す. Modのコードの境界はここだけで決める."""

import argparse
import enum
import json
import pathlib
import re
import subprocess
import sys
from typing import NamedTuple

ROOT = pathlib.Path(__file__).resolve().parent.parent
RUNTIMES = ("Fabric", "Forge", "NeoForge")
MINECRAFT_VERSION = re.compile(r"[0-9]+(\.[0-9]+)+")
TEST_INPUT_DIRECTORIES = (".github/", "scripts/", "docs/config/")
NOT_CODE_DIRECTORIES = ("docs/",)
NOT_CODE_FILES = ("renovate.json", "mise.toml")
NOT_CODE_NAMES = re.compile(r".*\.md|\.git.*|\.editorconfig")
MODULE_SETTINGS = re.compile(rf"(?:{'|'.join(RUNTIMES)})/{MINECRAFT_VERSION.pattern}/gradle\.properties")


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


class Kind(enum.StrEnum):
    """変えたパスの分類."""

    TEST_INPUT = "test_input"
    NOT_CODE = "not_code"
    MODULE_SETTINGS = "module_settings"
    MOD_CODE = "mod_code"


class Affected(NamedTuple):
    """変えたパスの分類と, CIでビルドするモジュールと, Releaseで作り直すモジュール."""

    paths: dict[Kind, list[str]]
    ci: list[Module]
    release: list[Module]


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


def use_utf8_output():
    """標準出力がUTF-8でない環境 (Windowsでリダイレクトしたときなど) でも日本語を出せるようにする."""
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(encoding="utf-8", errors=stream.errors)


def git(*arguments):
    result = subprocess.run(
        ["git", *arguments], cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="surrogateescape"
    )
    if result.returncode != 0:
        raise ModuleError(f"git {arguments[0]} が失敗した: {result.stderr.strip()}")
    return result.stdout


def changed_paths(base):
    """origin/<base> から分かれた所からHEADまでに変えたパス."""
    fork = git("merge-base", f"origin/{base}", "HEAD").strip()
    return git("diff", "--name-only", "--no-renames", "-z", fork, "HEAD").split("\0")[:-1]


def kind_of(path):
    """Modのコードの境界. 上から順に当てはめる."""
    name = path.rsplit("/", 1)[-1]
    if path.startswith(TEST_INPUT_DIRECTORIES):
        return Kind.TEST_INPUT
    if path.startswith(NOT_CODE_DIRECTORIES) or path in NOT_CODE_FILES or NOT_CODE_NAMES.fullmatch(name):
        return Kind.NOT_CODE
    if MODULE_SETTINGS.fullmatch(path):
        return Kind.MODULE_SETTINGS
    return Kind.MOD_CODE


def group_by_kind(paths):
    grouped = {}
    for path in sorted(set(paths)):
        grouped.setdefault(kind_of(path), []).append(path)
    return grouped


def newest_of_each_runtime(modules):
    return list({module.runtime: module for module in sorted(modules, key=lambda module: module.order)}.values())


def affected(paths, modules):
    """変えたパスから, CIでビルドするモジュールとReleaseで作り直すモジュールを決める. modulesは今あるモジュール."""
    grouped = group_by_kind(paths)
    modules = sorted(modules, key=lambda module: module.order)
    if Kind.MOD_CODE in grouped:
        release = modules
    else:
        settings = {module_at(path) for path in grouped.get(Kind.MODULE_SETTINGS, [])}
        release = [module for module in modules if module in settings]
    inputs = newest_of_each_runtime(modules) if Kind.TEST_INPUT in grouped else []
    ci = [module for module in modules if module in release or module in inputs]
    return Affected(grouped, ci, release)


def module_names(modules):
    return [str(module) for module in modules]


def add_compared(commands, name, description, output):
    command = commands.add_parser(name, help=description)
    command.add_argument("base", help="比べるブランチ. PRの向き先. 例: main")
    command.set_defaults(output=output)


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(metavar="出すもの", required=True)
    commands.add_parser("all", help="全てのモジュール").set_defaults(output=lambda _: module_names(all_modules()))
    commands.add_parser("none", help="空").set_defaults(output=lambda _: [])
    add_compared(
        commands,
        "changed",
        "origin/<base>との差でビルドするモジュール",
        lambda arguments: module_names(affected(changed_paths(arguments.base), all_modules()).ci),
    )
    add_compared(
        commands,
        "kinds",
        "origin/<base>との差のパスを分類ごとに",
        lambda arguments: group_by_kind(changed_paths(arguments.base)),
    )
    return parser.parse_args()


def main():
    use_utf8_output()
    arguments = parse_arguments()
    try:
        print(json.dumps(arguments.output(arguments)))
    except ModuleError as error:
        sys.exit(f"エラー: {error}")


if __name__ == "__main__":
    main()
