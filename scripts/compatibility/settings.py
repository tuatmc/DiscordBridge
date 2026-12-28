"""Puts the mod and the settings of the check into an installed game."""

import shutil
import struct
from pathlib import Path

from fake_discord import CHANNEL_ID, TOKEN

SERVER_PORT = 25566
PLAYER = "Check"
MOD_CONFIG = "config/discordnotify-server.toml"
# The mod must add the other items
CONFIGURED = ["[discord]", f'bot_token = "{TOKEN}"', f'channel_id = "{CHANNEL_ID}"']
SERVER_PROPERTIES = [
    "server-ip=127.0.0.1", f"server-port={SERVER_PORT}", "online-mode=false", "enforce-secure-profile=false",
    "white-list=false", "level-type=flat", "view-distance=4", "max-tick-time=-1", "sync-chunk-writes=false",
    # Nothing but the check may kill the player
    "difficulty=0", "spawn-monsters=false",
    # The first Forge for 1.9 crashes when a villager harvests beetroots
    "generate-structures=false",
]
OPTIONS = [
    "lang:en_us", "guiScale:2", "renderDistance:4", "pauseOnLostFocus:false", "onboardAccessibility:false",
    "skipMultiplayerWarning:true", "joinedFirstServer:true", "tutorialStep:none", "narrator:0",
    # Minecraft 1.7.10 crashes if it plays a sound without a sound device
    "soundCategory_master:0.0", "soundCategory_music:0.0",
]


def write(game, jar: Path):
    shutil.copy(jar, game.server / "mods")
    _write_lines(game.server / MOD_CONFIG, CONFIGURED)
    _write_lines(game.server / "server.properties", SERVER_PROPERTIES)
    _write_lines(game.server / "eula.txt", ["eula=true"])
    _write_lines(game.client / "options.txt", OPTIONS)
    (game.client / "servers.dat").write_bytes(_server_list(f"127.0.0.1:{SERVER_PORT}"))


def _write_lines(file, lines):
    file.parent.mkdir(exist_ok=True)
    file.write_text("\n".join(lines) + "\n")


def _server_list(address):
    """Return a server list with one server, in the NBT format."""
    entry = b"".join(b"\x08" + _text(name) + _text(address) for name in ("name", "ip")) + b"\x00"
    return b"\x0a" + _text("") + b"\x09" + _text("servers") + b"\x0a" + struct.pack("!i", 1) + entry + b"\x00"


def _text(value):
    return struct.pack("!H", len(value)) + value.encode()
