"""A game that writes a log."""

import os
import re
import signal
import subprocess
import sys
from pathlib import Path

from failed import Failed
from waiting import wait

# Forge for 1.14.4 to 1.20.1 can crash on its own config before it loads any mod
FORGE_CONFIG_CRASH = "FMLConfig.loadFrom("
COLOR = re.compile(r"\x1b\[[\d;]*m")


class Program:
    """A running game."""

    def __init__(self, command, directory, log: Path, **environment):
        self._command, self._directory, self._log = command, directory, log
        self._environment = {**os.environ, **environment}
        self._start()

    def _start(self):
        self._process = subprocess.Popen(
            self._command, cwd=self._directory, env=self._environment, start_new_session=True,
            stdin=subprocess.PIPE, stdout=self._log.open("wb"), stderr=subprocess.STDOUT)

    def becomes_ready(self, pattern):
        """Wait until the log contains the pattern. Start the game once more if Forge crashed on its own config."""
        result = self.finds(pattern, 240)
        if result or self.is_running() or FORGE_CONFIG_CRASH not in self.text():
            return result
        crash = self._log.rename(self._log.with_suffix(".crash.log"))
        print(f"Forge crashed on its own config, starting again: {crash.name}", file=sys.stderr, flush=True)
        self._start()
        return self.finds(pattern, 240)

    def text(self):
        return COLOR.sub("", self._log.read_text(errors="replace"))

    def is_running(self):
        return self._process.poll() is None

    def finds(self, pattern, seconds):
        """Wait until the log contains the pattern."""
        return wait(lambda: self.has(pattern), seconds, self.is_running)

    def has(self, pattern):
        return re.search(pattern, self.text())

    def enter(self, line):
        """Type a line into the console."""
        try:
            self._process.stdin.write(f"{line}\n".encode())
            self._process.stdin.flush()
        except OSError as error:
            raise Failed(f"The console is closed, so {line!r} was not run") from error

    def ends(self, seconds):
        """Wait until the program has ended."""
        try:
            return self._process.wait(seconds) is not None
        except subprocess.TimeoutExpired:
            return False

    def print_threads(self):
        """Make Java print its threads into the log."""
        self._process.send_signal(signal.SIGQUIT)

    def quit(self):
        """End all processes of the game, as when a user closes it."""
        self._signal(signal.SIGTERM)

    def kill(self):
        self._signal(signal.SIGKILL)

    def _signal(self, number):
        try:
            os.killpg(self._process.pid, number)
        except ProcessLookupError:
            pass
