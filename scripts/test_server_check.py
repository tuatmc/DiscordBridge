"""server_check.pyのjarの選び方のテスト. `python3 -m unittest discover -s scripts` で動かす."""

import contextlib
import io
import os
import pathlib
import tempfile
import unittest

from modules import Module
from server_check import CheckFailed, find_jar

FORGE = Module("Forge", "26.4")
OLD_FORGE_JAR = "discordbridge-0.1.0-forge-26.4-67.0.9.jar"
NEW_FORGE_JAR = "discordbridge-0.1.0-forge-26.4-67.0.10.jar"
OTHERS = (
    "discordbridge-0.1.0-forge-26.4.1-68.0.1.jar",
    "discordbridge-0.1.0-neoforge-26.4-26.4.0.34-beta.jar",
    "discordbridge-0.1.0-fabric-26.4-0.20.1-0.169.4.jar",
)


class FindJarTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.libs = pathlib.Path(directory.name)

    def add(self, name, age):
        jar = self.libs / name
        jar.touch()
        os.utime(jar, (1_000_000 - age, 1_000_000 - age))

    def find(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return find_jar(FORGE, self.libs).name

    def test_newest_jar_wins_whatever_the_name_order(self):
        self.add(OLD_FORGE_JAR, age=100)
        self.add(NEW_FORGE_JAR, age=0)
        self.assertEqual(self.find(), NEW_FORGE_JAR)

    def test_other_loaders_and_minecraft_versions_are_not_chosen(self):
        for name in OTHERS:
            self.add(name, age=0)
        self.add(OLD_FORGE_JAR, age=100)
        self.assertEqual(self.find(), OLD_FORGE_JAR)

    def test_no_jar_fails(self):
        for name in OTHERS:
            self.add(name, age=0)
        with self.assertRaises(CheckFailed):
            self.find()


if __name__ == "__main__":
    unittest.main()
