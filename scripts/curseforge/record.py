#!/usr/bin/env python3
"""Record which jars were sent to CurseForge, so that no run sends one twice.

claim notes that a jar is about to be sent and prints result=send, or why it must not be sent. An entry without a file
ID stays until stored or refused follows, and means that it is not clear whether CurseForge has the jar.

Usage: record.py claim <jar>             (in GitHub Actions, with GH_TOKEN)
       record.py stored <jar> <file ID>
       record.py refused <jar>
       record.py unclear < uploads.json  (stops with an error that names the unclear jars)
"""

import json
import sys
from datetime import UTC, datetime

import files
from download import DOWNLOAD_ERRORS
from history import is_by_hand, own_run
from modules import modules, parse
from notice import BY_HAND

NAME = "uploads.json"
PLACE = f"{NAME} on the branch {files.BRANCH}"
SEND = "send"
STORED = "stored"
UNCLEAR = "unclear"
SUPERSEDED = "superseded"
REASONS = {
    STORED: f"CurseForge has it. If its file was deleted there, remove its entry from {PLACE} and start Release by hand",
    UNCLEAR: "it is not clear whether CurseForge has it",
    SUPERSEDED: "a higher version was sent",
}


def main():
    match sys.argv[1:]:
        case ["claim", jar]:
            print(f"result={claim(files.module_of(jar), own_run())}")
        case ["stored", jar, file]:
            confirm(files.module_of(jar), int(file))
        case ["refused", jar]:
            refuse(files.module_of(jar))
        case ["unclear"]:
            stop_if_unclear({upload["jar"] for upload in json.load(sys.stdin)})
        case _:
            sys.exit(__doc__)


def read():
    """Return the entries by the directory of the module: the highest version that was sent."""
    return files.read(NAME)


def claim(module, own):
    """Return whether this run may send the jar. If so, note it first."""
    note = {"version": module.properties["version"], "sent": f"{datetime.now(UTC):%Y-%m-%dT%H:%M:%SZ}"}
    results = []

    def change(old):
        has_noted = SEND in results and old and note.items() <= old.items()
        if has_noted:
            return old
        results.append(judge(old, note["version"], own))
        return {**note, "before": without_before(old)} if results[-1] == SEND else old
    try:
        write(module, change, "Send")
    except DOWNLOAD_ERRORS as error:
        sys.exit(f"::error::{module.jar_name} is not sent, because {PLACE} cannot be read or changed ({error}). Fix the "
                 "access to it, then press \"Re-run failed jobs\".")
    if results[-1] != SEND:
        print(f"::notice::{module.jar_name} is not sent, because {REASONS[results[-1]]}", file=sys.stderr)
    return results[-1]


def without_before(entry):
    return entry and {name: value for name, value in entry.items() if name != "before"}


def judge(entry, version, own):
    """Only a person who started a run after an unclear upload can have looked whether CurseForge has the jar."""
    if not entry or parse(entry["version"]) < parse(version):
        return SEND
    if parse(entry["version"]) > parse(version):
        return SUPERSEDED
    if "file" in entry:
        return STORED
    return SEND if is_by_hand(own) and own["created_at"] > entry["sent"] else UNCLEAR


def confirm(module, file):
    entry = {"version": module.properties["version"], "file": file}
    try:
        write(module, lambda _: entry, "Stored")
    except DOWNLOAD_ERRORS as error:
        sys.exit(f"::error::The jar is stored, but this is not recorded ({error}). Put this entry into {PLACE}: "
                 f"{files.line(module.directory, entry)}")


def refuse(module):
    """Bring back the entry from before the claim, so that a later run can send the jar."""
    write(module, before_claim, "Refused")


def before_claim(entry):
    """Only a claim has the entry from before. Another try after a lost answer finds that one and must leave it."""
    return entry["before"] if entry and "before" in entry else entry


def write(module, change, action):
    files.write(module.directory, change, f"{action}: {module.jar_name}", NAME)


def stop_if_unclear(jars):
    entries = read()
    unclear = [module.jar_name for module in modules()
               if module.jar_name in jars and is_unclear(module, entries.get(module.directory))]
    if unclear:
        sys.exit(f"::error::It is not clear whether CurseForge stored {', '.join(unclear)}. No re-run sends this again. "
                 f"If CurseForge has it, add its ID as \"file\" to the entry in {PLACE}. "
                 f"{BY_HAND}")


def is_unclear(module, entry):
    return bool(entry) and entry["version"] == module.properties["version"] and "file" not in entry


def is_stored(module, entry):
    """Is this version or a higher one on CurseForge?"""
    if not entry or parse(entry["version"]) < parse(module.properties["version"]):
        return False
    return "file" in entry or entry["version"] != module.properties["version"]


if __name__ == "__main__":
    main()
