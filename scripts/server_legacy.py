"""Forge 1.7.10を, GTNHと同じmodern-Java bootstrapで検証する."""

import json
import pathlib
import re
import zipfile

from server_process import CheckFailed

FORGE = "1.7.10-10.13.4.1614"
LWJGL3IFY = "3.1.0"
UNIMIXINS = "0.3.1"
MOJANG_MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"


def library_path(coordinate):
    """Mavenの通常jarのパス. 取得先ディレクトリから外れない名前だけを受け取る."""
    parts = coordinate.split(":")
    if len(parts) != 3 or any(not part or "/" in part or "\\" in part or ".." in part for part in parts):
        raise CheckFailed(f"Invalid library coordinate: {coordinate!r}")
    group, artifact, version = parts
    if not re.fullmatch(r"[A-Za-z0-9_-]+(?:\.[A-Za-z0-9_-]+)*", group):
        raise CheckFailed(f"Invalid Maven group: {group!r}")
    return pathlib.PurePosixPath(group.replace(".", "/"), artifact, version, f"{artifact}-{version}.jar")


def read_download(url, target, download):
    download(url, target)
    return json.loads(target.read_text(encoding="utf-8"))


def install_vanilla(server, download):
    manifest = read_download(MOJANG_MANIFEST, server / "version-manifest.json", download)
    version = next(version for version in manifest["versions"] if version["id"] == "1.7.10")
    metadata = read_download(version["url"], server / "minecraft-version.json", download)
    download(metadata["downloads"]["server"]["url"], server / "minecraft_server.1.7.10.jar")


def install_forge(server, download):
    version = FORGE + "-1.7.10"
    url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{version}/forge-{version}-installer.jar"
    installer = server / "installer.jar"
    download(url, installer)
    with zipfile.ZipFile(installer) as archive:
        profile = json.loads(archive.read("install_profile.json"))
        expected = f"forge-{version}-universal.jar"
        if profile["install"]["filePath"] != expected:
            raise CheckFailed("Unexpected legacy Forge installer layout")
        (server / expected).write_bytes(archive.read(expected))
    for library in profile["versionInfo"]["libraries"]:
        if not library.get("serverreq"):
            continue
        path = library_path(library["name"])
        target = server / "libraries" / path
        target.parent.mkdir(parents=True, exist_ok=True)
        repository = library.get("url", "https://libraries.minecraft.net/")
        download(repository.rstrip("/") + "/" + path.as_posix(), target)


def install(server, loader, download):
    """固定のForge/lwjgl3ify/UniMixinsで, Java21以降向けの最小サーバーを作る."""
    if loader.version != FORGE:
        raise CheckFailed(f"Forge 1.7.10 smoke test requires {FORGE}")
    install_vanilla(server, download)
    install_forge(server, download)
    release = f"https://github.com/GTNewHorizons/lwjgl3ify/releases/download/{LWJGL3IFY}"
    download(f"{release}/lwjgl3ify-{LWJGL3IFY}-forgePatches.jar", server / "lwjgl3ify-forgePatches.jar")
    download(f"{release}/lwjgl3ify-{LWJGL3IFY}.jar", server / "mods" / f"lwjgl3ify-{LWJGL3IFY}.jar")
    download(
        f"https://raw.githubusercontent.com/GTNewHorizons/lwjgl3ify/{LWJGL3IFY}/java9args.txt",
        server / "java9args.txt",
    )
    mixins = f"unimixins-all-1.7.10-{UNIMIXINS}.jar"
    download(
        f"https://github.com/LegacyModdingMC/UniMixins/releases/download/{UNIMIXINS}/%2B{mixins}",
        server / "mods" / ("+" + mixins),
    )
    return ["@java9args.txt", "-jar", "lwjgl3ify-forgePatches.jar"]
