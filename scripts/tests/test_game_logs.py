"""What the logs of a server tell about the mod. The game shows these errors only now and then, or never."""

import sys
import unittest
from pathlib import Path

sys.path.append(str(Path(__file__).resolve().parents[1] / "compatibility"))
import logs

HARMLESS = """\
[12:00:00] [main/INFO] [FML]: Found mod discordnotify
[12:00:01] [main/WARN] [ForgeConfigSpec]: Configuration file config/discordnotify-server.toml is not correct. Correcting
[12:00:02] [Server thread/ERROR] [minecraft/Other]: Something else
java.lang.IllegalStateException: Other
\tat net.minecraft.Other.run(Other.java:1)
"""
WARNING = "[12:00:03] [DiscordNotify-Gateway/WARN] [de.su.di.di.ga.GatewaySession/]: Disconnected\n"
FOREIGN_LOGGER = """\
[12:00:04] [Server thread/ERROR] [minecraft/MinecraftServer]: Failed
java.lang.IllegalStateException: Failed
\tat dev.sugawa.discordnotify.BridgeService.start(BridgeService.java:1)
"""
DROPPED = """\
[12:00:05] [Netty/ERROR] [minecraft/Connection]: Failed
java.lang.IllegalArgumentException: Duplicate handler name: neoforge:vanilla_filter
\tat io.netty.channel.DefaultChannelPipeline.checkDuplicateName(DefaultChannelPipeline.java:1)
"""
MOD_FRAME = "\tat dev.sugawa.discordnotify.mixin.PlayerListMixin.join(PlayerListMixin.java:1)\n"
THREADS = """\
Full thread dump OpenJDK 64-Bit Server VM:

"DiscordNotify-Gateway" #40 [99] daemon prio=5 os_prio=0 waiting on condition
\tat dev.sugawa.discordnotify.discord.gateway.GatewayThread.run(GatewayThread.java:1)

"Timer-0" #41 [98] prio=5 os_prio=0 waiting on condition
\tat java.util.TimerThread.run(Timer.java:1)
"""
MOD_THREAD = '\n"Sender" #42 [97] prio=5 os_prio=0 waiting\n\tat dev.sugawa.discordnotify.Sender.run(Sender.java:1)\n'


class GameLogs(unittest.TestCase):

    def test_problems_of_the_mod_are_told_from_others(self):
        self.assertEqual([], logs.mod_problems(HARMLESS + WARNING, "Disconnected"))
        self.assertEqual([WARNING.strip(), FOREIGN_LOGGER.strip()],
                         logs.mod_problems(HARMLESS + WARNING + FOREIGN_LOGGER, "Reconnecting"))

    def test_only_the_known_error_of_neoforge_allows_to_join_again(self):
        self.assertTrue(logs.is_dropped_by_neoforge(HARMLESS + DROPPED))
        self.assertFalse(logs.is_dropped_by_neoforge(HARMLESS))
        self.assertFalse(logs.is_dropped_by_neoforge(DROPPED + MOD_FRAME))

    def test_only_a_thread_of_the_mod_that_is_no_daemon_keeps_java_alive(self):
        self.assertEqual([], logs.threads_of_mod(THREADS))
        self.assertEqual([MOD_THREAD.strip()], logs.threads_of_mod(THREADS + MOD_THREAD))


if __name__ == "__main__":
    unittest.main()
