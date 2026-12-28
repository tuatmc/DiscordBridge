"""Lets the player join. NeoForge 26.4 can drop a client without a loader, then the player joins again."""

import re
import sys

import logs
from failed import Failed, require
from settings import PLAYER
from waiting import wait

LOGIN = rf"{PLAYER}\[/[\d.]+:\d+\] logged in"
LOGOUT = r"lost connection|Disconnecting "
ATTEMPTS = 8


def join(server, player, forget_dropped_attempt):
    """Start the client and return the number of the attempt that stayed. Only the known error allows another one."""
    player.start()
    for attempt in range(1, ATTEMPTS + 1):
        start = len(server.text())
        player.joins()
        if _stays(server, player, start):
            return attempt
        is_known = server.is_running() and logs.is_dropped_by_neoforge(server.text()[start:])
        require(is_known, "The client could not join")
        print(f"NeoForge dropped the client in attempt {attempt}", file=sys.stderr, flush=True)
        forget_dropped_attempt()
    raise Failed(f"NeoForge dropped the client {ATTEMPTS} times")


def _stays(server, player, start):
    """Wait until the player joined and was not dropped soon after."""
    def log():
        return server.text()[start:]

    def has_result():
        return re.search(f"{LOGIN}|{LOGOUT}", log()) or logs.is_dropped_by_neoforge(log())

    wait(has_result, 60, lambda: server.is_running() and player.is_running())
    return re.search(LOGIN, log()) and not wait(lambda: re.search(LOGOUT, log()), 5, server.is_running)
