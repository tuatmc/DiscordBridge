"""Looks at what a server left: its log, the token of the bot, and the config file."""

import tomllib
from pathlib import Path

import logs
from fake_discord import CHANNEL_ID, TOKEN
from settings import MOD_CONFIG

# The check itself drops the connection, and leaves out items of the config
EXPECTED_WARNING = (r"/WARN\].*(Disconnected from Discord \(code 4000\)\. Reconnecting in \d+ s"
                    r"|Correcting \S+/discordnotify-server\.toml\. Its previous content is in )")
DEFAULT_CONFIG = Path(__file__).with_name("default_config.toml")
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
        values = _values(tomllib.loads((server / MOD_CONFIG).read_text()))
    except (OSError, tomllib.TOMLDecodeError) as error:
        return [f"The config file cannot be read: {error!r}"]
    expected = _expected_values()
    return [f"The config file has a wrong value: {item} is {values.get(item)!r} instead of {expected.get(item)!r}"
            for item in sorted(values.keys() | expected.keys()) if values.get(item) != expected.get(item)]


def _expected_values():
    changed = {"minecraft.language": CONFIGURED_LANGUAGE, "discord.bot_token": TOKEN, "discord.channel_id": CHANNEL_ID}
    return _values(tomllib.loads(DEFAULT_CONFIG.read_text())) | changed


def _values(table, prefix=""):
    """Return all values by their full names."""
    values = {}
    for name, value in table.items():
        values |= _values(value, f"{prefix}{name}.") if isinstance(value, dict) else {f"{prefix}{name}": value}
    return values
