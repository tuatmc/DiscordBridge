"""専用サーバーにDiscordBridgeを入れて起動し, コマンドが動いて正常に止まるかを確かめる."""

import argparse
import os
import pathlib
import re
import shutil
import signal
import sys
import tempfile
import time
from typing import NamedTuple

from modules import ROOT, Module, ModuleError, all_modules, read_properties, use_utf8_output
from server_install import Loader, install, write_settings
from server_log import check_log
from server_process import WINDOWS, CheckFailed, Console, running, wait_for_exit

REPORTS = ROOT / "build" / "server-check"
EULA = "https://aka.ms/MinecraftEULA"
LOADER_VERSION = re.compile(r"[0-9][0-9A-Za-z.+-]*")
MEMORY = "-Xmx2G"
NOT_CONNECTED = "Not connected to Discord"
START_SECONDS = 180
COMMAND_SECONDS = 15
STOP_SECONDS = 60


class Target(NamedTuple):
    """確かめるモジュールと, 使うjarとJava."""

    module: Module
    jar: pathlib.Path
    java: pathlib.Path


def required(properties, key):
    if not properties.get(key):
        raise CheckFailed(f"gradle.properties に {key} が無い")
    return properties[key]


def loader_at(runtime, properties, suffix):
    if runtime != "Fabric":
        return Loader(required(properties, runtime.lower() + suffix))
    return Loader(required(properties, "fabric-loader" + suffix), required(properties, "fabric-api" + suffix))


def loaders_to_check(runtime, properties, version, fabric_api):
    """指定が無ければ, 最低のバージョンとビルドのバージョン."""
    if fabric_api and runtime != "Fabric":
        raise CheckFailed("--fabric-api はFabricだけで使える")
    built = loader_at(runtime, properties, "")
    if version or fabric_api:
        return [Loader(version or built.version, fabric_api or built.fabric_api)]
    return list(dict.fromkeys([loader_at(runtime, properties, ".min"), built]))


def find_module(name):
    for module in all_modules():
        if str(module) == name:
            return module
    raise CheckFailed(f"知らないモジュール: {name!r} (例: Fabric:26.3)")


def find_jar(module, libs=ROOT / "build" / "libs"):
    """jar名の残りの規則はGradleだけが決めるので, 当たったjarのうち一番新しいものを使う."""
    pattern = f"discordbridge-*-{module.runtime.lower()}-{module.minecraft}-*.jar"
    jars = list(libs.glob(pattern))
    if not jars:
        raise CheckFailed(f"build/libs/{pattern} が無い. 先にビルドするか --jar で指定する")
    newest = max(jars, key=lambda jar: jar.stat().st_mtime_ns)
    if len(jars) > 1:
        print(f"jarが{len(jars)}個ある. 一番新しい {newest.name} を使う", flush=True)
    return newest


def existing_jar(path):
    if not path.is_file():
        raise CheckFailed(f"jarが無い: {path}")
    return path


def find_java(properties):
    variable = "JDK_21" if required(properties, "java-version") == "21" else "JAVA_HOME"
    java = pathlib.Path(os.environ.get(variable, ""), "bin", "java.exe" if WINDOWS else "java")
    if not java.is_absolute() or not java.is_file():
        raise CheckFailed(f"環境変数 {variable} にJDKの場所が要る")
    return java


def check_console(console):
    console.wait_for("Done (", START_SECONDS)
    console.wait_for(NOT_CONNECTED, COMMAND_SECONDS)
    before_help = len(console.output())
    console.send("discordbridge help")
    console.wait_for("discordbridge reload", COMMAND_SECONDS, before_help)
    console.send("stop")
    wait_for_exit(console.process, STOP_SECONDS, "サーバー")


def install_and_check(server, target, loader):
    (server / "mods").mkdir()
    arguments = install(server, target.module, loader, target.java)
    shutil.copy(target.jar, server / "mods")
    write_settings(server)
    log = server / "console.log"
    with running([target.java, MEMORY, *arguments, "nogui"], server, log) as process:
        check_console(Console(process, log))
    check_log(log, NOT_CONNECTED)


def keep_logs(server, report):
    report.mkdir(parents=True)
    for log in server.glob("*.log"):
        shutil.copy(log, report)
    for name in ("logs", "crash-reports"):
        if (server / name).is_dir():
            shutil.copytree(server / name, report / name)


def check(target, loader):
    report = REPORTS / f"{target.module.runtime}-{target.module.minecraft}-{loader}"
    shutil.rmtree(report, ignore_errors=True)
    with tempfile.TemporaryDirectory(prefix="server-check-", ignore_cleanup_errors=True) as directory:
        server = pathlib.Path(directory)
        try:
            install_and_check(server, target, loader)
        except (CheckFailed, OSError):
            keep_logs(server, report)
            raise


def succeeds(target, loader):
    started = time.monotonic()
    try:
        check(target, loader)
    except (CheckFailed, OSError) as error:
        print(f"失敗 {target.module} {loader}: {error}", flush=True)
        return False
    print(f"OK {target.module} {loader} ({time.monotonic() - started:.0f}秒)", flush=True)
    return True


def loader_version(text):
    if not LOADER_VERSION.fullmatch(text):
        raise argparse.ArgumentTypeError(f"バージョンの形でない: {text!r}")
    return text


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("module", help="例: Fabric:26.3")
    parser.add_argument("--accept-eula", action="store_true", help=f"{EULA} に同意する")
    parser.add_argument("--jar", type=pathlib.Path, help="既定はbuild/libsのjar")
    parser.add_argument("--loader", type=loader_version, help="gradle.propertiesと同じ形. 例: 26.3-66.1.12")
    parser.add_argument("--fabric-api", type=loader_version, help="例: 0.169.4+26.3")
    return parser.parse_args()


def prepare(args):
    module = find_module(args.module)
    properties = read_properties(module)
    loaders = loaders_to_check(module.runtime, properties, args.loader, args.fabric_api)
    jar = existing_jar(args.jar) if args.jar else find_jar(module)
    return Target(module, jar, find_java(properties)), loaders


def interrupt(*_):
    raise KeyboardInterrupt


def main():
    use_utf8_output()
    args = parse_arguments()
    if not args.accept_eula:
        sys.exit(f"エラー: MinecraftのEULA ({EULA}) に同意して --accept-eula を付ける")
    for name in ("SIGTERM", "SIGHUP"):
        if hasattr(signal, name):
            signal.signal(getattr(signal, name), interrupt)
    try:
        target, loaders = prepare(args)
        results = [succeeds(target, loader) for loader in loaders]
    except (CheckFailed, ModuleError) as error:
        sys.exit(f"エラー: {error}")
    except KeyboardInterrupt:
        sys.exit("中断した")
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()
