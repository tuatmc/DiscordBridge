"""1.7.10の取得先とログ判定が, 本体の問題を見逃さないことを確かめる."""

import pathlib
import tempfile
import unittest

from server_legacy import library_path
from server_log import check_log
from server_process import CheckFailed


class LegacyServerTest(unittest.TestCase):
    def test_maven_coordinate(self):
        self.assertEqual(
            library_path("com.google.guava:guava:17.0").as_posix(),
            "com/google/guava/guava/17.0/guava-17.0.jar",
        )
        for coordinate in ("../../bad:a:1", "group:a:../1", "g:a:1:extra", "g::1", "g:a\\x:1", ".:a:1", "g.:a:1"):
            with self.subTest(coordinate=coordinate), self.assertRaises(CheckFailed):
                library_path(coordinate)

    def test_legacy_and_modern_log_warnings(self):
        for logger in ("DiscordBridge", "DiscordBridge/"):
            with self.subTest(logger=logger), tempfile.TemporaryDirectory() as directory:
                log = pathlib.Path(directory, "console.log")
                log.write_text(f"[12:34:56] [Server thread/WARN] [{logger}]: Not connected to Discord\n")
                check_log(log, "Not connected to Discord")

    def test_legacy_mod_error_is_not_hidden_by_warning(self):
        with tempfile.TemporaryDirectory() as directory:
            log = pathlib.Path(directory, "console.log")
            log.write_text(
                "[12:34:56] [Server thread/WARN] [DiscordBridge]: Not connected to Discord\n"
                "[12:34:57] [Server thread/ERROR] [FML]: exception\n"
                "java.lang.NoSuchMethodError: dev.sugawa.discordbridge.forge1710.LegacyServer\n"
            )
            with self.assertRaises(CheckFailed):
                check_log(log, "Not connected to Discord")


if __name__ == "__main__":
    unittest.main()
