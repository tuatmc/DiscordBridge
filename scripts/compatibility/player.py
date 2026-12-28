"""Plays Minecraft without the mod, through the screen and the keyboard."""

import itertools
import re
import time
from pathlib import Path

from failed import require
from program import Program
from screen import ENTER, ESCAPE, HEIGHT, Screen
from waiting import wait

# The field for typing darkens the first of these areas, but not the one above it
CHAT_FIELD, ABOVE_CHAT_FIELD = (10, HEIGHT - 26, 200, HEIGHT - 6), (10, HEIGHT - 56, 200, HEIGHT - 34)
# Opens the list of servers in the title screen, and after a lost connection
LIST_BUTTON = (427, 300)
# Forge for 1.7.10 has it lower
FIRST_SERVER = ((308, 118), (308, 160))
JOIN_BUTTON = (218, 395)
RESPAWN_BUTTON = (427, 284)
# The title screen comes a moment after this. Before it, some versions crash on a click, or when they join
LOADED = "Sound engine started"


class Player:
    """The client."""

    def __init__(self, game, results: Path):
        self._game, self._results = game, results
        self.screen = self._client = None
        self._spoke_at = 0

    def start(self):
        self.screen = Screen(Path("/tmp"))
        self._client = Program(
            self._game["client_command"], self._game["client"], self._results / "client.log",
            DISPLAY=Screen.NAME, LIBGL_ALWAYS_SOFTWARE="1", ALSOFT_DRIVERS="null",
            SDL_VIDEO_FORCE_EGL="1")  # Minecraft 26.4 finds no graphics otherwise

    def is_running(self):
        return self._client is not None and self._client.is_running()

    def joins(self):
        """Choose the server in the list. The clicks do nothing where there is no button."""
        connections = self._connections()
        servers = itertools.cycle(FIRST_SERVER)

        def connects():
            if not self._client.has(LOADED):
                return False
            for place in (LIST_BUTTON, next(servers), JOIN_BUTTON):
                self.screen.click(*place)
                time.sleep(0.5)
            return wait(lambda: self._connections() > connections, 3)

        require(wait(connects, 240, self.is_running), "The client did not start, or did not find the server in its list")

    def _connections(self):
        return self._client.text().count("Connecting to ")

    def sees(self, pattern, seconds=20):
        """Wait until the chat shows the pattern after what the player said last."""
        return wait(lambda: re.search(rf"\[CHAT\].*{pattern}", self._game_log()[self._spoke_at:]), seconds,
                    self.is_running)

    def _game_log(self):
        """Not the output, because the launcher takes a name like <Alice> for XML with some loaders."""
        return (Path(self._game["client"]) / "logs/latest.log").read_text(errors="replace")

    def says(self, text):
        """Type into the chat."""
        require(wait(self._opens_chat, 60, self.is_running), "The chat of the client did not open")
        self._spoke_at = len(self._game_log())
        self.screen.type(text)
        self.screen.press(ENTER)
        require(wait(lambda: not self._has_open_chat(), 20, self.is_running), "The chat of the client did not close")

    def _opens_chat(self):
        """The key does nothing while the world loads."""
        if self._has_open_chat():
            return True
        self.screen.press(ord("t"))
        return wait(self._has_open_chat, 3)

    def _has_open_chat(self):
        """Look twice, because the screen can show parts of two pictures while it changes."""
        return self._shows_chat_field() and not time.sleep(0.2) and self._shows_chat_field()

    def _shows_chat_field(self):
        return self.screen.brightness(*CHAT_FIELD) < self.screen.brightness(*ABOVE_CHAT_FIELD) * 0.7

    def respawns(self):
        """The button does nothing at first. The chat opens only in the world."""
        def is_back():
            self.screen.click(*RESPAWN_BUTTON)
            return self._opens_chat()

        require(wait(is_back, 60, self.is_running), "The player did not respawn")

    def opens_inventory(self):
        for key in (ord("e"), ESCAPE):
            self.screen.press(key)
            time.sleep(1)

    def quits(self):
        self._client.quit()

    def takes_picture(self, name):
        """Keep what the screen shows."""
        if self.screen:
            self.screen.save(self._results / f"{name}.png")

    def kill(self):
        """Make sure that the client is gone."""
        if self._client:
            self._client.kill()
