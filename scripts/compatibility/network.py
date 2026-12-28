"""Stands in for the internet on 127.0.0.1: a proxy that knows only the fake hosts and refuses all others.

The mod reaches it through the standard Java properties for a proxy and a trust store.
"""

import json
import shutil
import ssl
import subprocess
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit

import websocket
from fake_discord import API_HOST, GATEWAY_HOST, RESUME_HOST, Discord
from fake_mojang import ASSETS_HOST, META_HOST, OLD_META_HOST, Mojang

PROXY_PORT = 8443
PASSWORD = "changeit"
FAKE_HOSTS = (API_HOST, GATEWAY_HOST, RESUME_HOST, META_HOST, OLD_META_HOST, ASSETS_HOST)
# Minecraft and the loaders ask these also without the mod
TOLERATED_HOSTS = {"files.minecraftforge.net", "maven.neoforged.net"}


def prepare(directory: Path, java):
    """Create a certificate that only the server of the check trusts."""
    shutil.rmtree(directory, ignore_errors=True)
    directory.mkdir(parents=True)
    key, certificate = directory / "key.pem", directory / "certificate.pem"
    _run("openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-subj", "/CN=DiscordNotify check",
         "-addext", "subjectAltName=" + ",".join(f"DNS:{host}" for host in FAKE_HOSTS),
         "-keyout", key, "-out", certificate)
    _run(Path(java).with_name("keytool"), "-importcert", "-noprompt", "-file", certificate,
         "-keystore", directory / "trusted.jks", "-storetype", "JKS", "-storepass", PASSWORD)
    (directory / "hosts").write_text("127.0.0.1 localhost\n")


def _run(*command):
    subprocess.run([str(part) for part in command], check=True, capture_output=True)


def java_options(directory):
    """Return the options that make a server use the proxy and trust the certificate."""
    proxy = " ".join(f"-D{scheme}.proxyHost=127.0.0.1 -D{scheme}.proxyPort={PROXY_PORT}" for scheme in ("http", "https"))
    return f"{proxy} -Djavax.net.ssl.trustStore={directory}/trusted.jks -Djavax.net.ssl.trustStorePassword={PASSWORD}"


class Network:
    """Runs in threads that end with the process."""

    def __init__(self, directory: Path, discord: Discord, mojang: Mojang, log):
        self.discord, self.mojang, self.log = discord, mojang, log
        self.refused = set()
        self.tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        self.tls.load_cert_chain(directory / "certificate.pem", directory / "key.pem")

    def start(self):
        proxy = ThreadingHTTPServer(("127.0.0.1", PROXY_PORT), _Proxy)
        proxy.daemon_threads = True
        proxy.network = self
        threading.Thread(target=proxy.serve_forever, daemon=True).start()

    def unknown_hosts(self):
        """Return the hosts that neither the mod nor the game is known to use."""
        return sorted(self.refused - TOLERATED_HOSTS)


class _Handler(BaseHTTPRequestHandler):
    """Writes no log of its own."""

    protocol_version = "HTTP/1.1"

    @property
    def network(self) -> Network:
        return self.server.network

    def log_message(self, *_):
        pass


class _Proxy(_Handler):
    """Opens tunnels to the fake hosts."""

    def do_CONNECT(self):
        host, _, port = self.path.rpartition(":")
        if host not in FAKE_HOSTS or port != "443":
            self._refuse(host)
            return
        self.send_response(200)
        self.end_headers()
        self.close_connection = True
        try:
            with self.network.tls.wrap_socket(self.connection, server_side=True) as secure:
                _FakeHost(secure, host, self.server)
        except OSError as error:
            self.network.log(f"The connection to {host} failed: {error}")

    def _refuse(self, host):
        self.network.log(f"Refused: {host}")
        self.network.refused.add(host)
        self.send_error(502)

    def _refuse_plain(self):
        self._refuse(urlsplit(self.path).hostname)

    do_GET = do_HEAD = do_POST = _refuse_plain


class _FakeHost(_Handler):
    """Answers as the host of the tunnel."""

    def __init__(self, connection, host, server):
        self._host = host
        super().__init__(connection, None, server)

    def do_GET(self):
        if self._host in (GATEWAY_HOST, RESUME_HOST):
            self._open_gateway()
        elif self._host == API_HOST:
            self._answer_as_discord(b"")
        else:
            self._answer_as_mojang()

    def do_POST(self):
        self._answer_as_discord(self.rfile.read(int(self.headers["Content-Length"])))

    def _open_gateway(self):
        if self.path != "/?v=10&encoding=json":
            self.network.discord.problems.append(f"Wrong path for the gateway: {self.path}")
        self.send_response(101)
        self.send_header("Upgrade", "websocket")
        self.send_header("Connection", "Upgrade")
        self.send_header("Sec-WebSocket-Accept", websocket.accept(self.headers["Sec-WebSocket-Key"]))
        self.end_headers()
        self.close_connection = True
        self.network.discord.serve_gateway(self.connection, self._host)

    def _answer_as_discord(self, body):
        status, answer = self.network.discord.answer(self.command, self.path, self.headers, body)
        self._answer(status, json.dumps(answer).encode())

    def _answer_as_mojang(self):
        content = self.network.mojang.answer(self._host, self.path)
        self.network.log(f"Mojang: {self._host}{self.path} {'found' if content else 'missing'}")
        self._answer(200 if content else 404, content or b"")

    def _answer(self, status, content):
        self.send_response(status)
        self.send_header("Content-Length", str(len(content)))
        self.end_headers()
        self.wfile.write(content)
