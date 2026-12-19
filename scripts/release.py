"""Modのバージョンのリリースを作るか更新する計画と, その本文と, mainに入れたときの変わり方を出す."""

import argparse
import json
import pathlib
import sys

from modules import ModuleError, use_utf8_output
from release_plan import ReleaseError, make_plan, mod_version, plan_from_json, plan_json, read_release
from release_text import notes, status


def release_of(arguments):
    return read_release(f"v{mod_version()}", arguments.release)


def command_plan(arguments):
    return plan_json(make_plan(release_of(arguments), arguments.full))


def command_status(arguments):
    release = release_of(arguments)
    return status(make_plan(release, arguments.full), release)


def command_notes(arguments):
    plan = plan_from_json(json.loads(arguments.plan.read_text(encoding="utf-8")))
    return notes(plan, arguments.jars, arguments.kept)


def add_release_options(command):
    command.add_argument("--full", action="store_true", help="全てのjarを作り直す")
    command.add_argument("--release", type=pathlib.Path, help="`gh release view --json` の代わりに読むJSONのファイル")


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(metavar="出すもの", required=True)
    plan = commands.add_parser("plan", help="リリースをどう変えるか (JSON)")
    add_release_options(plan)
    plan.set_defaults(output=command_plan)
    summary = commands.add_parser("status", help="今のコミットをmainに入れたら, リリースがどう変わるか (Markdown)")
    add_release_options(summary)
    summary.set_defaults(output=command_status)
    body = commands.add_parser("notes", help="リリースの本文. --jars が無ければ, 作るjarの所は空ける")
    body.add_argument("plan", type=pathlib.Path, help="plan の出力のファイル")
    body.add_argument("--jars", type=pathlib.Path, help="作ったjarのディレクトリ")
    body.add_argument("--kept", type=pathlib.Path, help="残すjarのうち, digest が空のものを落としたディレクトリ")
    body.set_defaults(output=command_notes)
    return parser.parse_args()


def main():
    use_utf8_output()
    arguments = parse_arguments()
    try:
        print(arguments.output(arguments))
    except (ReleaseError, ModuleError) as error:
        sys.exit(f"エラー: {error}")


if __name__ == "__main__":
    main()
