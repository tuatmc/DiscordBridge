import io
import pathlib
import tempfile
import unittest
import zipfile

from import_legacy_translations import merge_overlay, parse_lang, save


class ImportLegacyTranslationsTest(unittest.TestCase):
    def test_utf8_and_literal_values(self):
        self.assertEqual(
            parse_lang("\ufeff# header\nachievement.test=日本語=値\\n\n=skip\n".encode()),
            {"achievement.test": "日本語=値\\n"},
        )

    def test_forceload_has_priority_and_unrelated_files_are_ignored(self):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w") as archive:
            archive.writestr("config/txloader/forceload/one/lang/ja_JP.lang", "key=forced")
            archive.writestr("config/txloader/load/two/lang/ja_JP.lang", "key=loaded\nother=日本語")
            archive.writestr("config/txloader/load/two/lang/en_US.lang", "key=English")
            archive.writestr("GregTech_ja_JP.lang", "languagefile { S:key=bad }")
        with zipfile.ZipFile(buffer) as archive:
            values, count = merge_overlay(archive, "ja_jp")
        self.assertEqual(values, {"key": "forced", "other": "日本語"})
        self.assertEqual(count, 2)

    def test_existing_overrides_require_replace_and_are_backed_up(self):
        with tempfile.TemporaryDirectory() as directory:
            path = pathlib.Path(directory, "ja_jp.lang")
            path.write_text("custom=original", encoding="utf-8")
            with self.assertRaises(FileExistsError):
                save(path, {"new": "日本語"}, False)
            save(path, {"new": "日本語"}, True)
            backups = list(path.parent.glob("*.bak"))
            self.assertEqual(len(backups), 1)
            self.assertEqual(backups[0].read_text(encoding="utf-8"), "custom=original")
            self.assertIn("new=日本語", path.read_text(encoding="utf-8"))
