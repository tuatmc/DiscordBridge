"""Which versions are due, and what one failed download does to the others."""

import contextlib
import io
import sys
import unittest
from pathlib import Path
from unittest import mock

sys.path.append(str(Path(__file__).resolve().parents[1] / "compatibility"))
import check
import targets
from loaders import Loader
from modules import Module
from unchecked import allows, unchecked

RELEASES = ["1.21.2", "1.21.11", "1.21.10", "1.21.1", "1.21", "1.20.4"]
NEWEST = {"1.21": "21.0.167", "1.21.1": "21.1.269", "1.21.10": "21.10.64"}
JAR = "discordnotify-1.20.5-2.0.0-neoforge.jar"


class NewLoaders(unittest.TestCase):

    def setUp(self):
        self.newest = dict(NEWEST)
        ranges = {"minecraftRange": "[1.20.5,1.21.10]", "loaderRange": "[20.5.0-beta,21.10.64]"}
        self.properties = {"version": "2.0.0", **ranges}
        self.module = Module("NeoForge", "1.20.5")
        self.replace(Module, "properties", self.properties)
        self.replace(targets, "releases", lambda: RELEASES)
        self.replace(targets, "find_loader", self.find_loader)
        self.replace(targets, "retried", lambda action, *arguments: action(*arguments))

    def replace(self, owner, name, value):
        patch = mock.patch.object(owner, name, value)
        patch.start()
        self.addCleanup(patch.stop)

    def find_loader(self, _, minecraft):
        loader = self.newest.get(minecraft)
        if loader == "broken":
            raise OSError("HTTP Error 429")
        return loader and Loader({"newestLoader": loader}, "")

    def test_everything_but_the_newest_checked_version_is_due_at_first(self):
        self.assertEqual(["1.21", "1.21.1"], unchecked(self.module, set()))

    def test_an_open_range_ends_before_its_newest_checked_version(self):
        self.properties.update(minecraftRange="[1.20.5,1.22)", newestMinecraft="1.21.1")
        self.assertEqual(["1.21"], unchecked(self.module, set()))

    def test_only_what_did_not_pass_stays_due(self):
        passed = {f"{JAR} NeoForge-1.21-21.0.167"}
        self.assertEqual(["1.21.1"], unchecked(self.module, passed))
        passed.add(f"{JAR} NeoForge-1.21.1-21.1.269")
        self.assertEqual([], unchecked(self.module, passed))

    def test_a_new_loader_or_a_new_version_of_the_jar_is_due_again(self):
        passed = {f"{JAR} NeoForge-1.21-21.0.167", f"{JAR} NeoForge-1.21.1-21.1.269"}
        self.newest["1.21.1"] = "21.1.270"
        self.assertEqual(["1.21.1"], unchecked(self.module, passed))
        self.properties["version"] = "2.0.1"
        self.assertEqual(["1.21", "1.21.1"], unchecked(self.module, passed))

    def test_a_fabric_api_older_than_the_range_is_not_checked(self):
        self.properties["fabricApiRange"] = "[0.14.0+build.371-1.16,)"
        for version, expected in (("0.13.1+build.370-1.16", False), ("0.18.0+build.387-1.16.1", True)):
            with self.subTest(version):
                self.assertEqual(expected, allows(self.module, targets.Target("Fabric", "1.16", "0.20.1", version)))

    def test_a_failed_download_never_looks_like_nothing_new(self):
        self.newest["1.21"] = "broken"
        self.assertRaises(OSError, unchecked, self.module, set())

    def test_a_failed_download_neither_fails_the_jar_nor_stops_the_other_versions(self):
        self.newest["1.21"] = "broken"
        self.replace(check, "check", mock.Mock(return_value=0))
        arguments = ["check.py", __file__, "NeoForge:1.20.5", "1.21", "1.21.1"]
        with mock.patch.object(sys, "argv", arguments), contextlib.redirect_stdout(io.StringIO()):
            with self.assertRaises(SystemExit) as end:
                check.main()
        self.assertEqual(75, end.exception.code)
        self.assertEqual("NeoForge-1.21.1-21.1.269", str(check.check.call_args.args[0]))


if __name__ == "__main__":
    unittest.main()
