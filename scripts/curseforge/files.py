"""JSON files on a branch of their own, because the upload API of CurseForge cannot list files.

files.json has the files that can get more Minecraft versions, and uploads.json what was sent (see record.py).
"""

import base64
import json
import os
import subprocess
import sys
from pathlib import Path

sys.path.append(str(Path(__file__).resolve().parents[1] / "minecraft"))
from download import retried
from modules import modules

BRANCH = "curseforge-files"
NAME = "files.json"
PLACE = f"{NAME} on the branch {BRANCH}"


def module_of(jar):
    return next(module for module in modules() if module.jar_name == jar)


def read(name=NAME):
    """Return the entries by the directory of the module."""
    return retried(read_once, name)[0]


def write(directory, change, message, name=NAME):
    """Replace an entry by what change makes of it, or remove it if that is None. Every try reads it again, which also
    solves a conflict.
    """
    retried(write_once, directory, change, message, name)


def read_once(name):
    """Return the entries and the hash of the file."""
    answer = request(f"{name}?ref={BRANCH}")
    return json.loads(base64.b64decode(answer["content"])), answer["sha"]


def write_once(directory, change, message, name):
    entries, sha = read_once(name)
    old = entries.pop(directory, None)
    new = change(old)
    if new == old:
        return
    if new is not None:
        entries[directory] = new
    content = base64.b64encode(text(entries).encode()).decode()
    body = {"branch": BRANCH, "message": message, "content": content, "sha": sha}
    request(name, "-X", "PUT", "--input", "-", body=json.dumps(body))


def request(path, *options, body=None):
    command = ["gh", "api", f"repos/{os.environ['GITHUB_REPOSITORY']}/contents/{path}", *options]
    return json.loads(subprocess.run(command, input=body, check=True, stdout=subprocess.PIPE, text=True).stdout)


def text(entries):
    lines = (f"  {line(directory, entry)}" for directory, entry in entries.items())
    return "{\n" + ",\n".join(lines) + "\n}\n"


def line(directory, entry):
    return f"{json.dumps(directory)}: {json.dumps(entry)}"
