"""サーバーとインストーラーのプロセスを動かす."""

import contextlib
import os
import signal
import subprocess
import time

WINDOWS = os.name == "nt"


class CheckFailed(Exception):
    """確認に失敗した."""


def kill(process):
    """子のプロセスも含めて止める."""
    if process.poll() is None:
        if WINDOWS:
            subprocess.run(["taskkill", "/F", "/T", "/PID", str(process.pid)], capture_output=True)
            process.kill()
        else:
            os.killpg(process.pid, signal.SIGKILL)
    process.wait()


@contextlib.contextmanager
def running(command, directory, log):
    """抜けるときに必ず止めるプロセス."""
    with open(log, "wb") as output:
        process = subprocess.Popen(
            command,
            cwd=directory,
            stdin=subprocess.PIPE,
            stdout=output,
            stderr=subprocess.STDOUT,
            start_new_session=True,
        )
    try:
        yield process
    finally:
        kill(process)


def wait_for_exit(process, seconds, name):
    try:
        code = process.wait(seconds)
    except subprocess.TimeoutExpired:
        raise CheckFailed(f"{name}が{seconds}秒以内に終わらない") from None
    if code != 0:
        raise CheckFailed(f"{name}の終了コードが {code}")


class Console:
    """起動中のサーバーのコンソール."""

    def __init__(self, process, log):
        self.process = process
        self.log = log

    def output(self):
        return self.log.read_bytes()

    def wait_for(self, text, seconds, start=0):
        """出力のstartバイト目より後にtextが出るまで待つ."""
        deadline = time.monotonic() + seconds
        while time.monotonic() < deadline:
            ended = self.process.poll() is not None
            if text.encode() in self.output()[start:]:
                return
            if ended:
                raise CheckFailed(f"「{text}」が出る前に終了した (終了コード {self.process.returncode})")
            time.sleep(0.3)
        raise CheckFailed(f"「{text}」が{seconds}秒以内に出ない")

    def send(self, line):
        try:
            self.process.stdin.write(f"{line}\n".encode())
            self.process.stdin.flush()
        except OSError:
            raise CheckFailed(f"「{line}」を送る前に終了した") from None
