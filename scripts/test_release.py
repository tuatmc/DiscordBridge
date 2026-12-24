"""リリースの計画のうち, 間違えやすい所のテスト. `python3 -m unittest discover -s scripts` で動かす."""

import unittest

from modules import Module
from release_plan import Action, Asset, Release, Version, built_commit, jars_of, update_plan
from release_text import DEVELOPMENT_NOTICE, UNOFFICIAL_NOTICE, notice_section

VERSION = Version(0, 1, 0)
FORGE = Module("Forge", "26.4")
FORGE_NEXT = Module("Forge", "26.4.1")
NEOFORGE = Module("NeoForge", "26.4")
COMMIT = "0123456789abcdef0123456789abcdef01234567"


def asset(name, state="uploaded"):
    return Asset(name, state, "")


def release(*assets, prerelease=True):
    return Release("v0.1.0", "", list(assets), prerelease)


FORGE_JAR = asset("discordbridge-0.1.0-forge-26.4-67.0.6.jar")
FORGE_NEXT_JAR = asset("discordbridge-0.1.0-forge-26.4.1-68.0.1.jar")
NEOFORGE_JAR = asset("discordbridge-0.1.0-neoforge-26.4-26.4.0.34-beta.jar")


class JarPrefixTest(unittest.TestCase):
    def test_minecraft_version_ends_at_the_dash(self):
        assets = [FORGE_JAR, FORGE_NEXT_JAR]
        self.assertEqual(jars_of(FORGE, VERSION, assets), [FORGE_JAR])
        self.assertEqual(jars_of(FORGE_NEXT, VERSION, assets), [FORGE_NEXT_JAR])

    def test_forge_does_not_match_neoforge(self):
        assets = [FORGE_JAR, NEOFORGE_JAR]
        self.assertEqual(jars_of(FORGE, VERSION, assets), [FORGE_JAR])
        self.assertEqual(jars_of(NEOFORGE, VERSION, assets), [NEOFORGE_JAR])

    def test_other_mod_version_and_old_name_do_not_match(self):
        assets = [asset("discordbridge-0.2.0-forge-26.4-67.0.6.jar"), asset("discordbridge-forge-26.4-0.1.0.jar")]
        self.assertEqual(jars_of(FORGE, VERSION, assets), [])


class UpdatePlanTest(unittest.TestCase):
    def plan(self, current, changed=(), modules=(FORGE, NEOFORGE)):
        return update_plan(VERSION, current, list(modules), list(changed), COMMIT, "")

    def test_nothing_changed(self):
        plan = self.plan(release(FORGE_JAR, NEOFORGE_JAR))
        self.assertEqual((plan.action, plan.build, plan.keep), (Action.NONE, [], [FORGE_JAR, NEOFORGE_JAR]))

    def test_rebuilds_changed_and_all_when_unknown(self):
        self.assertEqual(self.plan(release(FORGE_JAR, NEOFORGE_JAR), [NEOFORGE]).build, [NEOFORGE])
        plan = update_plan(VERSION, release(FORGE_JAR, NEOFORGE_JAR), [FORGE, NEOFORGE], None, None, "")
        self.assertEqual(plan.build, [FORGE, NEOFORGE])

    def test_rebuilds_a_module_without_exactly_one_jar(self):
        old_loader = asset("discordbridge-0.1.0-forge-26.4-67.0.5.jar")
        self.assertEqual(self.plan(release(FORGE_JAR, old_loader, NEOFORGE_JAR)).build, [FORGE])
        self.assertEqual(self.plan(release(FORGE_JAR)).build, [NEOFORGE])

    def test_leftovers_are_not_jars_but_are_cleaned(self):
        leftovers = [asset("next-" + NEOFORGE_JAR.name), asset(NEOFORGE_JAR.name.replace("34", "35"), "starter")]
        plan = self.plan(release(FORGE_JAR, NEOFORGE_JAR, *leftovers))
        self.assertEqual((plan.action, plan.build, plan.keep), (Action.UPDATE, [], [FORGE_JAR, NEOFORGE_JAR]))
        self.assertEqual(self.plan(release(FORGE_JAR, asset(NEOFORGE_JAR.name, "starter"))).build, [NEOFORGE])

    def test_removed_module_is_an_update(self):
        plan = self.plan(release(FORGE_JAR, NEOFORGE_JAR), modules=[FORGE])
        self.assertEqual((plan.action, plan.build, plan.keep), (Action.UPDATE, [], [FORGE_JAR]))


class DevelopmentVersionTest(unittest.TestCase):
    def test_wrong_mark_is_an_update_without_building(self):
        for version, marked in ((VERSION, False), (Version(1, 0, 0), True)):
            jar = asset(FORGE_JAR.name.replace("0.1.0", str(version)))
            plan = update_plan(version, release(jar, prerelease=marked), [FORGE], [], COMMIT, "")
            self.assertEqual((plan.action, plan.build), (Action.UPDATE, []))

    def test_notices(self):
        self.assertEqual(notice_section(VERSION), [DEVELOPMENT_NOTICE, "", UNOFFICIAL_NOTICE, ""])
        self.assertEqual(notice_section(Version(1, 0, 0)), [UNOFFICIAL_NOTICE, ""])


class BuiltCommitTest(unittest.TestCase):
    def test_reads_only_the_last_line(self):
        self.assertEqual(built_commit(f"表\r\n\r\njarを作ったコミット: {COMMIT}\r\n"), COMMIT)
        self.assertIsNone(built_commit(f"jarを作ったコミット: {COMMIT}\n\n手で足した行"))
        self.assertIsNone(built_commit(""))


if __name__ == "__main__":
    unittest.main()
