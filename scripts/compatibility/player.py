"""Plays Minecraft without the mod, through the screen and the keyboard."""

import time
from pathlib import Path

from failed import require
from program import Program
from screen import ENTER, ESCAPE, HEIGHT, Screen
from waiting import wait

# The field for typing darkens the bottom left corner
CHAT_FIELD = (10, HEIGHT - 26, 200, HEIGHT - 6)
BACK_TO_LIST = (427, 280)
FIRST_SERVER = (308, 118)
JOIN_BUTTON = (218, 395)


class Player:
    """The client, which joins the server when it starts."""

    def __init__(self, game, results: Path):
        self._game, self._results = game, results
        self.screen = self._client = None

    def start(self):
        self.screen = Screen(Path("/tmp"))
        self._client = Program(
            self._game["client_command"], self._game["client"], self._results / "client.log",
            DISPLAY=Screen.NAME, LIBGL_ALWAYS_SOFTWARE="1", ALSOFT_DRIVERS="null",
            SDL_VIDEO_FORCE_EGL="1")  # Minecraft 26.4 finds no graphics otherwise

    def is_running(self):
        return self._client is not None and self._client.is_running()

    def join_again(self):
        """Choose the server in the list, which comes after the message about the lost connection."""
        for place in (BACK_TO_LIST, FIRST_SERVER, JOIN_BUTTON):
            self.screen.click(*place)
            time.sleep(1)

    def sees(self, pattern, seconds=20):
        """Wait until the chat shows the pattern."""
        return self._client.finds(rf"\[CHAT\].*{pattern}", seconds)

    def says(self, text):
        """Type into the chat."""
        require(wait(self._opens_chat, 60, self.is_running), "The chat of the client did not open")
        self.screen.type(text)
        self.screen.press(ENTER)

    def _opens_chat(self):
        """The key does nothing while the world loads."""
        before = self.screen.brightness(*CHAT_FIELD)
        self.screen.press(ord("t"))
        return wait(lambda: self.screen.brightness(*CHAT_FIELD) < before * 0.7, 3)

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
