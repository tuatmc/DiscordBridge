"""Stands in for Discord: takes messages over its REST API, and speaks the gateway over a WebSocket."""

import itertools
import json
import queue
import re
from dataclasses import dataclass

import websocket
from waiting import wait

API_HOST, GATEWAY_HOST = "discord.com", "gateway.discord.gg"
# Discord names another host for resuming too
RESUME_HOST = "gateway-us-east1-b.discord.gg"
# Not a real one, only its form
TOKEN = ".".join(("check" * 5, "check1", "check" * 7))
GUILD_ID, CHANNEL_ID, BOT_ID, USER_ID = (f"{number}00000000000000000" for number in range(1, 5))
CHANNEL_NAME = "check-channel"
SESSION_ID = "check-session"
INTENTS = 1 | 1 << 9 | 1 << 15  # GUILDS, GUILD_MESSAGES, MESSAGE_CONTENT
DISPATCH, HEARTBEAT, IDENTIFY, RESUME, HELLO, HEARTBEAT_ACK = 0, 1, 2, 6, 10, 11
HEARTBEAT_INTERVAL = 20000
UNKNOWN_ERROR = 4000


@dataclass(frozen=True)
class Message:
    """What people see of an embed."""

    title: str | None = None
    author: str | None = None
    icon: str | None = None
    description: str | None = None

    def __str__(self):
        return ", ".join(f"{name} {value!r}" for name, value in vars(self).items() if value is not None)


def read_message(body):
    """Return the message in the body of a request, which must have one embed and nothing else to see."""
    if body.get("content") or len(body["embeds"]) != 1:
        raise ValueError("not exactly one embed")
    embed = body["embeds"][0]
    author = embed.get("author", {})
    return Message(embed.get("title"), author.get("name"), author.get("icon_url"), embed.get("description"))


class Discord:
    """What the mod did, and what happens to it."""

    def __init__(self, mod_version, log):
        self._user_agent = f"DiscordBot (https://github.com/tuatmc/DiscordNotify, {mod_version})"
        self._log = log
        self._answers = {}
        self._unexpected = []
        self._numbers = itertools.count(1)
        self._events = queue.Queue()
        self.sequence = 0
        self.greetings = []
        self.heartbeats = 0
        self.problems = []

    # What the check calls

    def expect(self, message, seconds=60):
        """Take one message that arrived, or wait for it. Return whether it came."""
        if not wait(lambda: message in self._unexpected, seconds):
            return False
        self._unexpected.remove(message)
        return True

    def unexpected(self):
        """Return the messages that nobody expected."""
        return list(self._unexpected)

    def say(self, name, text, attachment=None):
        """Send a message of a person to the mod."""
        user = {"id": USER_ID, "username": name.lower(), "global_name": name}
        files = [{"id": "1", "filename": attachment, "url": f"https://cdn.discordapp.com/attachments/1/1/{attachment}"}]
        self._say(user, text, files if attachment else [])

    def say_as_bot(self, text):
        """Send a message of the bot itself to the mod, as Discord does after each message."""
        self._say({"id": BOT_ID, "username": "check-bot", "bot": True}, text, [])

    def _say(self, author, text, attachments):
        message = {"id": str(next(self._numbers)), "type": 0, "guild_id": GUILD_ID, "channel_id": CHANNEL_ID,
                   "author": author, "member": {"nick": None}, "content": text, "attachments": attachments,
                   "mentions": []}
        self._events.put(("MESSAGE_CREATE", message))

    def drop_connection(self):
        self._events.put(None)

    # REST

    def answer(self, method, path, headers, body):
        """Return the status and the JSON for a request."""
        self._log(f"Discord: {method} {path} {body.decode(errors='replace')}")
        if (method, path) == ("GET", "/api/v10/gateway"):
            return 200, {"url": f"wss://{GATEWAY_HOST}"}
        if (method, path) == ("POST", f"/api/v10/channels/{CHANNEL_ID}/messages"):
            return self._take_message(headers, body)
        self.problems.append(f"Unexpected request to Discord: {method} {path}")
        return 404, {"message": "404: Not Found", "code": 0}

    def _take_message(self, headers, body):
        try:
            content = json.loads(body)
            self._check_request(headers, content)
            return 200, self._create_once(content)
        except (ValueError, KeyError) as error:
            self.problems.append(f"Discord got a wrong request: {error!r} in {body.decode(errors='replace')}")
            return 400, {"message": "400: Bad Request", "code": 0}

    def _create_once(self, content):
        """The mod sends a message again if it got no answer in time. Discord knows it by its nonce."""
        first, answer = self._answers.setdefault(
            content["nonce"], (content, {"id": str(next(self._numbers)), "channel_id": CHANNEL_ID}))
        if first is content:
            self._unexpected.append(read_message(content))
        elif first != content:
            raise ValueError("the nonce of another message")
        else:
            self._log("Discord: the message is known already")
        return answer

    def _check_request(self, headers, content):
        expected = {"Authorization": f"Bot {TOKEN}", "User-Agent": self._user_agent, "Content-Type": "application/json"}
        for name, value in expected.items():
            if headers[name] != value:
                raise ValueError(f"{name} is {headers[name]}")
        if content["allowed_mentions"] != {"parse": []}:
            raise ValueError("mentions are allowed")
        nonce = content["nonce"]
        if content["enforce_nonce"] is not True or not re.fullmatch(r".{1,25}", nonce):
            raise ValueError("wrong nonce")

    # Gateway

    def serve_gateway(self, connection, host):
        """Speak with the mod until one side closes."""
        socket = websocket.WebSocket(connection)
        self._send(socket, HELLO, {"heartbeat_interval": HEARTBEAT_INTERVAL})
        try:
            while True:
                if payload := socket.receive(0.1):
                    self._handle(socket, host, payload)
                if not self._send_event(socket):
                    socket.close(UNKNOWN_ERROR)
                    return
        except EOFError as end:
            self._log(f"Gateway: the mod closed the connection, {end}")

    def _handle(self, socket, host, payload):
        self._log(f"Gateway: got {json.dumps(payload)}")
        match payload:
            case {"op": 1}:
                self.heartbeats += 1
                self._send(socket, HEARTBEAT_ACK, None)
            case {"op": 2 | 6}:
                self.greetings.append((host, payload["op"], payload["d"]))
                self._answer_greeting(socket, payload["op"])
            case _:
                self.problems.append(f"Unexpected payload to the gateway: {payload}")

    def _answer_greeting(self, socket, opcode):
        if opcode == RESUME:
            self._dispatch(socket, "RESUMED", {})
            return
        self._dispatch(socket, "READY", {
            "v": 10, "user": {"id": BOT_ID, "username": "check-bot", "bot": True},
            "guilds": [{"id": GUILD_ID, "unavailable": True}],
            "session_id": SESSION_ID, "resume_gateway_url": f"wss://{RESUME_HOST}"})
        self._dispatch(socket, "GUILD_CREATE", {
            "id": GUILD_ID, "name": "Check", "roles": [], "threads": [],
            "channels": [{"id": CHANNEL_ID, "type": 0, "name": CHANNEL_NAME}]})

    def _send_event(self, socket):
        """Send what the check wants. Return False if it wants to drop the connection."""
        try:
            event = self._events.get_nowait()
        except queue.Empty:
            return True
        if event is None:
            return False
        self._dispatch(socket, *event)
        return True

    def _dispatch(self, socket, event, data):
        self.sequence += 1
        self._log(f"Gateway: send {event} {json.dumps(data)}")
        socket.send({"op": DISPATCH, "s": self.sequence, "t": event, "d": data})

    @staticmethod
    def _send(socket, opcode, data):
        socket.send({"op": opcode, "s": None, "t": None, "d": data})
