"""空のディレクトリに専用サーバーを入れる."""

import socket
import subprocess
from typing import NamedTuple
from urllib.parse import quote

from server_log import FABRIC_CONFIG
from server_process import WINDOWS, CheckFailed, running, wait_for_exit

FABRIC_META = "https://meta.fabricmc.net/v2/versions/loader"
FABRIC_INSTALLER = "1.1.2"
FABRIC_API = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api"
INSTALLERS = {
    "Forge": "https://maven.minecraftforge.net/net/minecraftforge/forge",
    "NeoForge": "https://maven.neoforged.net/releases/net/neoforged/neoforge",
}
DOWNLOAD_SECONDS = 300
INSTALL_SECONDS = 600


class Loader(NamedTuple):
    """サーバーに入れるローダー. fabric_apiはFabricだけ."""

    version: str
    fabric_api: str | None = None

    def __str__(self):
        return "-".join(filter(None, self))


def install(server, module, loader, java):
    """サーバーを入れ, 起動するときにJavaに渡す引数を返す."""
    if module.runtime == "Fabric":
        return install_fabric(server, module.minecraft, loader)
    if module.runtime == "Forge" and module.minecraft == "1.7.10":
        from server_legacy import install as install_legacy

        return install_legacy(server, loader, download)
    return install_forge(server, module.runtime, loader, java)


def download(url, target):
    command = ["curl", "--silent", "--show-error", "--fail", "--location", "--proto", "=https"]
    command += ["--retry", "3", "--retry-all-errors", "--max-time", str(DOWNLOAD_SECONDS), "--output", str(target), url]
    if subprocess.run(command).returncode != 0:
        raise CheckFailed(f"取得できない: {url}")


def install_fabric(server, minecraft, loader):
    download(f"{FABRIC_META}/{minecraft}/{quote(loader.version)}/{FABRIC_INSTALLER}/server/jar", server / "server.jar")
    api = quote(loader.fabric_api)
    download(f"{FABRIC_API}/{api}/fabric-api-{api}.jar", server / "mods" / "fabric-api.jar")
    (server / "log4j2.xml").write_text(FABRIC_CONFIG)
    return ["-Dlog4j2.configurationFile=log4j2.xml", "-jar", "server.jar"]


def install_forge(server, runtime, loader, java):
    version = quote(loader.version)
    download(f"{INSTALLERS[runtime]}/{version}/{runtime.lower()}-{version}-installer.jar", server / "installer.jar")
    command = [java, "-jar", "installer.jar", "--installServer", "."]
    with running(command, server, server / "install.log") as installer:
        wait_for_exit(installer, INSTALL_SECONDS, "インストール")
    return [f"@{launch_arguments(server)}"]


def launch_arguments(server):
    """run.sh と run.bat がJavaに渡す引数のファイル."""
    name = "win_args.txt" if WINDOWS else "unix_args.txt"
    files = list((server / "libraries").rglob(name))
    if len(files) != 1:
        raise CheckFailed(f"インストールした {name} が{len(files)}個ある")
    return files[0].relative_to(server).as_posix()


def free_port():
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        return probe.getsockname()[1]


def write_settings(server, legacy=False):
    level_type = "FLAT" if legacy else "minecraft\\:flat"
    (server / "eula.txt").write_text("eula=true\n")
    (server / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={free_port()}\n"
        f"level-type={level_type}\ngenerate-structures=false\nsync-chunk-writes=false\n"
    )
