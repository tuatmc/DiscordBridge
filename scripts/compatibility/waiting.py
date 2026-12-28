"""Waits for something that other programs or threads do."""

import time


def wait(condition, seconds, is_alive=lambda: True):
    """Return the result of the condition, or what it returns last if it stays false or nothing can change it any more."""
    end = time.monotonic() + seconds
    while time.monotonic() < end and is_alive():
        if result := condition():
            return result
        time.sleep(0.2)
    return condition()
