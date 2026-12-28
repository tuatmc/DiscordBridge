"""Looks at what a server left: its log, the token of the bot, and the config file."""

import tomllib
from pathlib import Path

import logs
from fake_discord import CHANNEL_ID, TOKEN
from settings import MOD_CONFIG

# The check itself drops the connection, and leaves out items of the config
EXPECTED_WARNING = (r"/WARN\].*(Disconnected from Discord \(code 4000\)\. Reconnecting in \d+ s"
                    r"|Correcting \S+/discordnotify-server\.toml\. Its previous content is in )")
NOTIFICATIONS = ("player_join", "player_leave", "chat", "advancement", "death", "server_start", "server_stop", "botreload")
CONFIGURED_LANGUAGE = "ja-JP"


def log_problems(log, repository: Path):
    """Return what the mod did wrong. Leave out the directory, because it can contain the name of the mod."""
    found = logs.mod_problems(log.replace(str(repository), ""), EXPECTED_WARNING)
    return [f"In the log of the server: {entry[:600]}" for entry in found[:5]]


def token_problems(server: Path, results: Path):
    """Return the logs that contain the token. The log of the fake Discord has to."""
    files = {*results.glob("*.log"), *server.glob("logs/*"), *server.glob("crash-reports/*")} - {results / "network.log"}
    return [f"The token is in {file.name}" for file in sorted(files) if TOKEN.encode() in file.read_bytes()]


def config_problems(server: Path):
    """Return what is wrong in the config file, which the mod completed and changed."""
    try:
        config = tomllib.loads((server / MOD_CONFIG).read_text())
        values = _values(config)
    except (OSError, KeyError, tomllib.TOMLDecodeError) as error:
        return [f"The config file is not complete: {error!r}"]
    is_right = values == (CONFIGURED_LANGUAGE, TOKEN, CHANNEL_ID)
    return [] if is_right else [f"The config file has wrong values: {values}"]


def _values(config):
    """Return the values that the check set. Raise a KeyError if any item is missing."""
    minecraft, discord = config["minecraft"], config["discord"]
    for table, items in ((minecraft, ("op_permission", "allow_player_setup_bot_token")), (discord, ("ignore_bot",)),
                         (discord["chat"], ("enabled", "format")),
                         *((minecraft[name], ("enabled", "json")) for name in NOTIFICATIONS)):
        for item in items:
            table[item]
    return minecraft["language"], discord["bot_token"], discord["channel_id"]
