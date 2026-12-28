"""Plays through everything that the mod sends to Discord and to the game. Runs only in the sandbox.

Prints what is wrong and exits with 1, or prints nothing.

Usage: play.py <game as JSON> <directory for logs and screenshots>
"""

import json
import os
import re
import sys
import time
import tomllib
from pathlib import Path

import logs
import network
from dialect import Dialect
from failed import Failed, require
from fake_discord import (CHANNEL_ID, CHANNEL_NAME, GATEWAY_HOST, IDENTIFY, INTENTS, RESUME, RESUME_HOST, SESSION_ID,
                          TOKEN, Discord, Message)
from fake_mojang import Mojang
from player import Player
from program import Program
from settings import MOD_CONFIG, PLAYER
from waiting import wait

AVATAR = f"https://api.mcheads.org/head/{PLAYER}"
STARTED = Message(title="The server has started! :white_check_mark:")
STOPPED = Message(title="The server has stopped! :x:")
RELOADED = Message(title="DiscordNotify settings have been reloaded! :repeat:")
JOINED = Message(author=f"{PLAYER} joined the server!", icon=AVATAR)
LEFT = Message(author=f"{PLAYER} left the server!", icon=AVATAR)
LOGIN = rf"{PLAYER}\[/[\d.]+:\d+\] logged in"
LOGOUT = r"lost connection|Disconnecting "
JOIN_ATTEMPTS = 8
# The check itself drops this connection
EXPECTED_WARNING = r"/WARN\].*Disconnected from Discord \(code 4000\)\. Reconnecting in \d+ s"
NOTIFICATIONS = ("player_join", "player_leave", "chat", "advancement", "death", "server_start", "server_stop", "botreload")
LANGUAGE = "ja_jp"


class Play:
    """One check of a game."""

    def __init__(self, game, results: Path):
        self.game, self.results = game, results
        self.directory = Path(game["server"])
        mojang = Mojang(Path(game["minecraft_directory"]), game["minecraft"])
        self.dialect = Dialect(game["runtime"], game["minecraft"], mojang.translations(LANGUAGE))
        self.discord = Discord(game["mod_version"], self._log)
        self.network = network.Network(Path(game["network"]), self.discord, mojang, self._log)
        self.player = Player(game, results)
        self.server = None
        self.log_before_stop = None

    def _log(self, message):
        with (self.results / "network.log").open("a") as log:
            log.write(f"{time.strftime('%H:%M:%S')} {message}\n")

    def problems(self):
        """Go through the steps. Those in the middle do not need each other."""
        problems = []
        for steps, is_needed in ((self.beginning(), True), (self.middle(), False), (self.end(), True)):
            for step in steps:
                if problem := self._problem(step):
                    problems.append(problem)
                    if is_needed:
                        return problems + self._finish()
        return problems + self._finish()

    def beginning(self):
        return self.start_server, self.use_console, self.join

    def middle(self):
        steps = [self.chat, self.use_commands_of_the_game, self.use_commands_of_the_mod, self.receive_message,
                 self.change_language]
        if self.dialect.has_achievements:
            steps.append(self.earn_achievement_by_playing)
        if self.dialect.has_advancements:
            steps.append(self.earn_advancement)
        return steps

    def end(self):
        return self.die, self.resume, self.leave, self.stop

    def _problem(self, step):
        self._log(f"Step: {step.__name__}")
        try:
            step()
        except Failed as failure:
            self.player.takes_picture(step.__name__)
            return f"{step.__name__}: {failure}"
        if not self.server.is_running() and step != self.stop:
            return f"{step.__name__}: The server ended"
        return None

    # Steps

    def start_server(self):
        self.network.start()
        self.server = Program(self.game["server_command"], self.directory, self.results / "server.log",
                              JAVA_TOOL_OPTIONS=network.java_options(self.game["network"]))
        require(self.server.becomes_ready(r"Done \("), "The server did not start")
        self._expect(STARTED)
        greetings = self._greetings(1)
        require(greetings and self._identifies(*greetings[0]), f"The mod did not identify itself right: {greetings}")

    @staticmethod
    def _identifies(host, opcode, data):
        return (host, opcode, data.get("token"), data.get("intents")) == (GATEWAY_HOST, IDENTIFY, TOKEN, INTENTS)

    def _greetings(self, count):
        """Wait for the payloads that begin the connections."""
        wait(lambda: len(self.discord.greetings) >= count, 30, self.server.is_running)
        return self.discord.greetings

    def use_console(self):
        self.server.enter("discordnotify help")
        require(self.server.finds("DiscordNotify commands:", 20), "The console got no help")
        self.server.enter("discordnotify channel get")
        reply = re.escape(f"Discord channel: #{CHANNEL_NAME} ({CHANNEL_ID})")
        require(self.server.finds(reply, 20), "The console got no name of the channel")

    def join(self):
        """NeoForge 26.4 can drop the client, so join again, but only after this known error."""
        self.player.start()
        start, seconds = 0, 240
        for attempt in range(1, JOIN_ATTEMPTS + 1):
            if self._stays(start, seconds):
                self._log(f"Joined in attempt {attempt}")
                self._expect(JOINED)
                return
            log = self.server.text()[start:]
            require(self.server.is_running() and logs.is_dropped_by_neoforge(log), "The client could not join")
            print(f"NeoForge dropped the client in attempt {attempt}", file=sys.stderr, flush=True)
            self._forget_dropped_attempt()
            start, seconds = len(self.server.text()), 60
            self.player.join_again()
        raise Failed(f"NeoForge dropped the client {JOIN_ATTEMPTS} times")

    def _stays(self, start, seconds):
        """Wait until the player joined and was not dropped soon after."""
        def has(pattern):
            return re.search(pattern, self.server.text()[start:])
        wait(lambda: has(LOGIN) or has(LOGOUT) or logs.is_dropped_by_neoforge(self.server.text()[start:]), seconds,
             lambda: self.server.is_running() and self.player.is_running())
        return has(LOGIN) and not wait(lambda: has(LOGOUT), 5, self.server.is_running)

    def _forget_dropped_attempt(self):
        """It gives no message, or a join and a leave."""
        if self.discord.expect(JOINED, 5):
            self._expect(LEFT)

    def chat(self):
        text = "Hello from the game: 1 + 1 = 2"
        self.player.says(text)
        self._expect(self._of_player(PLAYER, text))

    @staticmethod
    def _of_player(author, description=None):
        return Message(author=author, icon=AVATAR, description=description)

    def use_commands_of_the_game(self):
        """None of these may reach Discord. What nobody expected is reported at the end."""
        self.server.enter(f"op {PLAYER}")
        if self.dialect.has_teams:
            self.server.enter("team add check")
            self.server.enter(f"team join check {PLAYER}")
        require(self.server.finds(f"Made {PLAYER} a server operator|Opped {PLAYER}", 20), "The player is no operator")
        self.player.says(f"/tell {PLAYER} secret-text")
        if self.dialect.can_tell_oneself:
            require(self.player.sees("secret-text"), "/tell did not work")
        commands = {"me": "waves-text", "say": "says-text"}
        if self.dialect.has_teams:
            commands["teammsg"] = "team-text"
        for command, text in commands.items():
            self.player.says(f"/{command} {text}")
            require(self.player.sees(text), f"/{command} did not work")

    def use_commands_of_the_mod(self):
        self.player.says("/discordnotify channel get")
        require(self.player.sees(f"Discord channel: #{CHANNEL_NAME}"), "The player got no name of the channel")
        self.player.says("/discordnotify bottoken remove")
        require(self.player.sees("Players are not allowed"), "The player was not refused")

    def receive_message(self):
        self.discord.say_as_bot("Text of the bot")
        self.discord.say("Alice", "Hello from Discord", "picture.png")
        require(self.player.sees(r"<Alice> Hello from Discord \[picture\.png\]"), "The message did not reach the game")
        require(not self.player.sees("Text of the bot", 1), "A message of the bot itself reached the game")

    def change_language(self):
        self.server.enter("discordnotify language ja-JP")
        self._expect(RELOADED)
        directory = self.directory / "discordnotify/lang" / self.game["minecraft"]
        require(wait(lambda: list(directory.glob(f"{LANGUAGE}.*[!p]")), 30, self.server.is_running),
                "The mod did not download the language")
        time.sleep(2)

    def earn_achievement_by_playing(self):
        for _ in range(2):
            self.player.opens_inventory()
        self._expect_advancement(self.dialect.inventory_title)

    def earn_advancement(self):
        """The second time it is already earned."""
        command, title = self.dialect.advancement(PLAYER)
        for _ in range(2):
            self.server.enter(command)
        self._expect_advancement(title)

    def _expect_advancement(self, title):
        self._expect(self._of_player(f"{PLAYER} has made the advancement [{title}]!"))

    def die(self):
        self.player.says("/kill")
        self._expect(self._of_player(self.dialect.killed(PLAYER)))

    def resume(self):
        """The mod must continue the session, and get what comes after it."""
        wait(lambda: self.discord.heartbeats, 10)
        require(self.discord.heartbeats, "The mod sent no heartbeat")
        expected = RESUME_HOST, RESUME, {"token": TOKEN, "session_id": SESSION_ID, "seq": self.discord.sequence}
        self.discord.drop_connection()
        greetings = self._greetings(2)
        require(greetings[1:] == [expected], f"The mod did not resume its session: {greetings[1:]}")
        self.discord.say("Bob", "Back again")
        require(self.player.sees("<Bob> Back again"), "The message after the reconnect did not reach the game")

    def leave(self):
        self.player.quits()
        self._expect(LEFT)

    def stop(self):
        start = time.time()
        self.server.enter("stop")
        self._expect(STOPPED)
        self._require_end()
        level = self.directory / "world/level.dat"
        require(level.exists() and level.stat().st_mtime >= start, "The world was not saved")

    def _require_end(self):
        """Some versions of the loaders hang after the stop, which is not the fault of the mod."""
        if self.server.ends(30):
            return
        self.log_before_stop = self.server.text()
        self.server.print_threads()
        time.sleep(3)
        threads = logs.threads_of_mod(self.server.text()[len(self.log_before_stop):])
        self.server.kill()
        require(not threads, "The mod keeps the stopped server alive:\n" + "\n".join(threads))
        print("The server did not end after the stop, but no thread of the mod is the reason", file=sys.stderr, flush=True)

    def _expect(self, message):
        require(self.discord.expect(message), f"Discord did not get: {message}")

    # After the steps

    def _finish(self):
        """Look at everything that no step asked for."""
        self.player.kill()
        if self.server:
            self.server.kill()
        problems = [f"Discord got a message that nobody expected: {message}" for message in self.discord.unexpected()]
        problems += self.discord.problems
        problems += [f"The server contacted an unknown host: {host}" for host in self.network.unknown_hosts()]
        return problems + self._log_problems() + self._token_problems() + self._config_problems()

    def _log_problems(self):
        """Leave out the directory of the repository, because its path can contain the name of the mod."""
        log = (self.log_before_stop or self.server.text()).replace(str(self.results.parents[3]), "")
        return [f"In the log of the server: {entry[:600]}" for entry in logs.mod_problems(log, EXPECTED_WARNING)[:5]]

    def _token_problems(self):
        files = [*self.results.glob("*.log"), *self.directory.glob("logs/*"), *self.directory.glob("crash-reports/*")]
        files.remove(self.results / "network.log")
        return [f"The token is in {file.name}" for file in files if TOKEN.encode() in file.read_bytes()]

    def _config_problems(self):
        try:
            config = tomllib.loads((self.directory / MOD_CONFIG).read_text())
            minecraft, discord = config["minecraft"], config["discord"]
            items = [minecraft["op_permission"], minecraft["allow_player_setup_bot_token"], discord["ignore_bot"],
                     discord["chat"]["enabled"], discord["chat"]["format"],
                     *(minecraft[name][key] for name in NOTIFICATIONS for key in ("enabled", "json"))]
            values = minecraft["language"], discord["bot_token"], discord["channel_id"]
        except (KeyError, tomllib.TOMLDecodeError) as error:
            return [f"The config file is not complete: {error!r}"]
        if None in items or values != ("ja-JP", TOKEN, CHANNEL_ID):
            return [f"The config file has wrong values: {values}"]
        return []


def main():
    problems = Play(json.loads(sys.argv[1]), Path(sys.argv[2])).problems()
    print("\n".join(problems))
    sys.stdout.flush()
    os._exit(bool(problems))


if __name__ == "__main__":
    main()
