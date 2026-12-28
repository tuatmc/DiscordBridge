#!/usr/bin/env python3
"""Print the modules whose jar has not passed with the newest loader of each Minecraft inside its range.

Prints a JSON list for build.yml, with the Minecraft versions to check. Leaves out those that CI checks at the ends.

Usage: unchecked.py <file with the lines of the passed checks>
"""

import re
import sys
from pathlib import Path

from targets import between, newest_target, passed_line

from changed import job, print_matrix
from detect import check_sources
from download import retried
from modules import modules, parse


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    passed = set(Path(sys.argv[1]).read_text().splitlines())
    retried(check_sources)
    due = ((module, unchecked(module, passed)) for module in modules())
    print_matrix(job(module, versions=" ".join(versions)) for module, versions in due if versions)


def unchecked(module, passed):
    """Return the Minecraft versions whose newest loader is not among the passed checks of this jar."""
    newest = (newest_target(module, minecraft) for minecraft in between(module))
    return [target.minecraft for target in newest
            if target and allows(module, target) and passed_line(module.jar_name, target) not in passed]


def allows(module, target):
    """Is the Fabric API in the range? The newest one for an old Minecraft can be older than the jar needs."""
    if target.fabric_api is None:
        return True
    versions = (module.properties["fabricApiRange"], target.fabric_api)
    oldest, newest = (parse(re.search(r"\d+(\.\d+)+", version)[0]) for version in versions)
    return oldest <= newest


if __name__ == "__main__":
    main()
