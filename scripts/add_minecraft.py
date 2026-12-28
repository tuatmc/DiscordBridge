"""新しいMinecraftのバージョンを1つ足し, 足したバージョンとランタイムをJSONで出す. 無ければ何も出さない."""

import argparse
import contextlib
import functools
import json
import pathlib
import re
import subprocess
import sys
import tempfile
from typing import NamedTuple
from xml.etree import ElementTree

from modules import ROOT, Module, ModuleError, all_modules, use_utf8_output

MOJANG = "https://piston-meta.mojang.com"
FABRIC_LOADER = "https://meta.fabricmc.net/v2/versions/loader"
FABRIC_API = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml"
FORGE = "https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml"
NEOFORGE = "https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml"
DOWNLOAD_SECONDS = 60
NUMBER = r"(0|[1-9][0-9]*)"
RELEASE = re.compile(rf"{NUMBER}\.{NUMBER}(\.[1-9][0-9]*)?")
LOADER = rf"{NUMBER}\.{NUMBER}\.{NUMBER}"
DOCUMENT = ROOT / "docs/ja/development.md"


class AddError(Exception):
    """足すものを決められない."""


class Addition(NamedTuple):
    """足すMinecraftのバージョンと, ランタイムごとのローダーのバージョン."""

    minecraft: str
    java: int
    loaders: dict[str, dict[str, str]]


def get(url):
    """HTTPの状態と本文. ForgeのMavenはPythonのHTTPを断るのでcurlを使う."""
    with tempfile.TemporaryDirectory() as directory:
        target = pathlib.Path(directory, "body")
        command = ["curl", "--silent", "--show-error", "--location", "--proto", "=https", "--retry", "3"]
        command += ["--max-time", str(DOWNLOAD_SECONDS), "--output", str(target), "--write-out", "%{http_code}", url]
        result = subprocess.run(command, stdout=subprocess.PIPE, text=True)
        if result.returncode != 0:
            raise AddError(f"取得できない: {url}")
        return int(result.stdout), target.read_bytes() if target.exists() else b""


def require_ok(url, status):
    if status != 200:
        raise AddError(f"HTTPの状態が{status}: {url}")


@contextlib.contextmanager
def reading(url):
    """応答の形が違うときの例外をまとめる."""
    try:
        yield
    except (ValueError, LookupError, TypeError, AttributeError, ElementTree.ParseError) as error:
        raise AddError(f"応答の形が違う: {url} ({error!r})") from error


@functools.cache
def maven_versions(url):
    status, body = get(url)
    require_ok(url, status)
    with reading(url):
        versions = [element.text or "" for element in ElementTree.fromstring(body).findall("versioning/versions/version")]
    if not versions:
        raise AddError(f"バージョンが1つも無い: {url}")
    return versions


def latest(versions, pattern):
    """patternに合うもののうち, 番号を数で比べて一番新しいもの."""
    matches = filter(None, (re.fullmatch(pattern, version) for version in versions))
    newest = max(matches, key=lambda match: tuple(map(int, match.groups())), default=None)
    return newest and newest[0]


def fabric_loader(minecraft):
    """最新の正式版. 未対応のバージョンには400と空の配列が返る."""
    url = f"{FABRIC_LOADER}/{minecraft}"
    status, body = get(url)
    with reading(url):
        entries = json.loads(body)
        if entries == [] and status in (200, 400):
            return None
        require_ok(url, status)
        loader = latest([entry["loader"]["version"] for entry in entries if entry["loader"]["stable"] is True], LOADER)
    if loader is None:
        raise AddError(f"正式版のローダーが無い: {url}")
    return loader


def fabric(minecraft):
    api = latest(maven_versions(FABRIC_API), rf"{LOADER}\+{re.escape(minecraft)}")
    loader = api and fabric_loader(minecraft)
    return {"fabric-loader": loader, "fabric-api": api} if loader else None


def forge(minecraft):
    version = latest(maven_versions(FORGE), rf"{re.escape(minecraft)}-{LOADER}")
    return {"forge": version} if version else None


def neoforge(minecraft):
    """26.4は26.4.0.x, 26.4.1は26.4.1.x. 正式版が無ければベータ版."""
    prefix = re.escape(minecraft if minecraft.count(".") == 2 else f"{minecraft}.0")
    versions = maven_versions(NEOFORGE)
    version = latest(versions, rf"{prefix}\.{NUMBER}") or latest(versions, rf"{prefix}\.{NUMBER}-beta")
    return {"neoforge": version} if version else None


FIND_LOADERS = {"Fabric": fabric, "Forge": forge, "NeoForge": neoforge}


def minecraft_releases():
    """正式版のバージョンと, その詳細のURL."""
    url = f"{MOJANG}/mc/game/version_manifest_v2.json"
    status, body = get(url)
    require_ok(url, status)
    with reading(url):
        releases = [version for version in json.loads(body)["versions"] if version["type"] == "release"]
        return {version["id"]: version["url"] for version in releases if RELEASE.fullmatch(version["id"])}


def java_version(minecraft, url):
    if not re.fullmatch(rf"{re.escape(MOJANG)}/v1/packages/[0-9a-f]{{40}}/{re.escape(minecraft)}\.json", url):
        raise AddError(f"{minecraft}の詳細のURLの形が違う: {url!r}")
    status, body = get(url)
    require_ok(url, status)
    with reading(url):
        details = json.loads(body)
        java = details["javaVersion"]["majorVersion"]
        if details["id"] != minecraft or type(java) is not int:
            raise ValueError(details["id"], java)
        return java


def require_known(newest, releases):
    """今あるバージョンが載っていない一覧は, 壊れているか古いとみなす."""
    for module in newest:
        if module.minecraft not in releases or not FIND_LOADERS[module.runtime](module.minecraft):
            raise AddError(f"今ある{module}が配布元の一覧に無い")


def find_addition(skipped):
    """足すもの. 対応したランタイムがあるうちで, 一番古いバージョン."""
    newest = {module.runtime: module for module in all_modules()}.values()
    releases = minecraft_releases()
    candidates = [
        [module for runtime in newest if (module := Module(runtime.runtime, minecraft)).order > runtime.order]
        for minecraft in releases.keys() - skipped
    ]
    candidates = sorted(filter(None, candidates), key=lambda modules: modules[0].number)
    if candidates:
        require_known(newest, releases)
    for modules in candidates:
        found = {module.runtime: FIND_LOADERS[module.runtime](module.minecraft) for module in modules}
        loaders = {runtime: versions for runtime, versions in found.items() if versions}
        if loaders:
            minecraft = modules[0].minecraft
            return Addition(minecraft, java_version(minecraft, releases[minecraft]), loaders)
    return None


def properties(java, versions):
    lines = [f"java-version={java}"]
    for key, version in versions.items():
        lines += [f"{key}={version}", f"{key}.min={version}"]
    return "\n".join(lines) + "\n"


def add_row(document, runtime, minecraft):
    """対応バージョンの表の, ランタイムの先頭に行を足す."""
    row = rf"^\| {runtime} (\| [0-9.]+ \| .*)$"
    document, count = re.subn(row, rf"| {runtime} | {minecraft} | 対応 |\n| .. \1", document, flags=re.MULTILINE)
    if count != 1:
        raise AddError(f"{DOCUMENT.relative_to(ROOT)} の対応バージョンの表に{runtime}の先頭の行が{count}個ある")
    return document


def write(addition):
    document = DOCUMENT.read_text(encoding="utf-8")
    for runtime in addition.loaders:
        document = add_row(document, runtime, addition.minecraft)
    DOCUMENT.write_text(document, encoding="utf-8", newline="\n")
    for runtime, versions in addition.loaders.items():
        target = ROOT / Module(runtime, addition.minecraft).properties_path
        target.parent.mkdir(exist_ok=True)
        target.write_text(properties(addition.java, versions), encoding="utf-8", newline="\n")


def minecraft_argument(text):
    if not RELEASE.fullmatch(text):
        raise argparse.ArgumentTypeError(f"Minecraftのバージョンの形でない: {text!r}")
    return text


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--skip", nargs="*", default=[], type=minecraft_argument, help="足さないバージョン")
    parser.add_argument("--release-pattern", action="store_true", help="Minecraftのバージョンの正規表現を出して終わる")
    return parser.parse_args()


def main():
    use_utf8_output()
    arguments = parse_arguments()
    if arguments.release_pattern:
        print(RELEASE.pattern)
        return
    try:
        addition = find_addition(set(arguments.skip))
        if addition:
            write(addition)
            print(json.dumps({"minecraft": addition.minecraft, "runtimes": list(addition.loaders)}))
    except (AddError, ModuleError) as error:
        sys.exit(f"エラー: {error}")


if __name__ == "__main__":
    main()
