"""Which modules a changed file can change."""

import sys
import unittest
from pathlib import Path
from types import SimpleNamespace

sys.path.append(str(Path(__file__).resolve().parents[1] / "minecraft"))
from changed import UNRELATED, affects

MODULES = [
    SimpleNamespace(runtime=runtime, name=name, properties={"core": core})
    for runtime, name, core in (
        ("Fabric", "1.19", "java8"),
        ("Fabric", "26.4", "java21"),
        ("Forge", "1.19.1", "java8"),
        ("Forge", "26.4", "java21"),
    )
]
OLD_FABRIC, NEW_FABRIC, OLD_FORGE, NEW_FORGE = MODULES


class AffectedModules(unittest.TestCase):

    def test_a_file_counts_for_the_modules_that_read_it(self):
        for file, expected in (
            ("core/shared/src/main/java/A.java", MODULES),
            ("core/java21/src/minecraft-26.4/java/A.java", [NEW_FABRIC, NEW_FORGE]),
            ("core/java8/build.gradle.kts", [OLD_FABRIC, OLD_FORGE]),
            ("Fabric/java21/src/main/java/A.java", [NEW_FABRIC]),
            ("Fabric/26.4/gradle.properties", [NEW_FABRIC]),
            ("Fabric/build.gradle.kts", [OLD_FABRIC, NEW_FABRIC]),
            ("gradle/mod.gradle.kts", MODULES),
            ("licenses/night-config/NOTICE.txt", MODULES),
        ):
            with self.subTest(file):
                self.assertEqual(expected, [module for module in MODULES if affects(file, module)])

    def test_files_that_no_jar_needs_build_nothing(self):
        for file in ("core/shared/src/test/java/A.java", "docs/config/ja_jp/discordnotify-server.toml",
                     "scripts/minecraft/raise.py", "config/checkstyle/checkstyle.xml", ".github/workflows/ci.yml",
                     "Readme.md"):
            with self.subTest(file):
                self.assertTrue(UNRELATED.match(file))


if __name__ == "__main__":
    unittest.main()
