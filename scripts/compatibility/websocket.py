"""The server side of a WebSocket (RFC 6455) without extensions. One thread both reads and writes."""

import base64
import hashlib
import json
import select
import struct

ACCEPT_KEY = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
TEXT, CLOSE, PING, PONG = 1, 8, 9, 10


def accept(key):
    """Return the Sec-WebSocket-Accept header for the key of the client."""
    return base64.b64encode(hashlib.sha1((key + ACCEPT_KEY).encode()).digest()).decode()


class WebSocket:
    """A connection after its handshake."""

    def __init__(self, connection):
        self._connection = connection
        self._received = b""

    def send(self, value):
        """Send a value as JSON."""
        self._send(TEXT, json.dumps(value).encode())

    def close(self, code):
        self._send(CLOSE, struct.pack("!H", code))

    def receive(self, seconds):
        """Return the next JSON value, or None if there is none in time. Raise EOFError when the client closes."""
        while (frame := self._next_frame()) is None:
            if not self._connection.pending() and not select.select([self._connection], [], [], seconds)[0]:
                return None
            data = self._connection.recv(65536)
            if not data:
                raise EOFError("without a close frame")
            self._received += data
        return self._read(*frame)

    def _read(self, opcode, content):
        if opcode == CLOSE:
            raise EOFError(f"code {struct.unpack('!H', content[:2])[0]}" if content else "without a code")
        if opcode == PING:
            self._send(PONG, content)
        return json.loads(content) if opcode == TEXT else None

    def _next_frame(self):
        """Take a whole frame from what arrived, or return None. The mod does not split messages into frames."""
        data = self._received
        if len(data) < 2:
            return None
        if not data[0] & 0x80 or not data[1] & 0x80:
            raise OSError("The client sent a part of a message, or did not mask it")
        size, start = data[1] & 0x7F, 2
        if size > 125:
            start += 2 if size == 126 else 8
            size = int.from_bytes(data[2:start])
        end = start + 4 + size
        if len(data) < end:
            return None
        mask, content = data[start : start + 4], data[start + 4 : end]
        self._received = data[end:]
        return data[0] & 0x0F, bytes(byte ^ mask[i % 4] for i, byte in enumerate(content))

    def _send(self, opcode, content):
        size = len(content)
        length = bytes([size]) if size < 126 else struct.pack("!BH", 126, size) if size < 65536 else struct.pack("!BQ", 127, size)
        self._connection.sendall(bytes([0x80 | opcode]) + length + content)
