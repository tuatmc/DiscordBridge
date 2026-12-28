"""The log of what the check and the fake hosts do."""

import queue
import threading
import time
from pathlib import Path


class NetworkLog:
    """Writes in a thread of its own, because a busy disk would delay the answers of the fake hosts."""

    def __init__(self, file: Path):
        self._file = file
        self._lines = queue.SimpleQueue()
        self._thread = threading.Thread(target=self._write_lines, daemon=True)
        self._thread.start()

    def write(self, message):
        self._lines.put(f"{time.strftime('%H:%M:%S')} {message}\n")

    def close(self):
        """Wait until everything is in the file."""
        self._lines.put(None)
        self._thread.join()

    def _write_lines(self):
        with self._file.open("a") as log:
            while (line := self._lines.get()) is not None:
                log.write(line)
                log.flush()
