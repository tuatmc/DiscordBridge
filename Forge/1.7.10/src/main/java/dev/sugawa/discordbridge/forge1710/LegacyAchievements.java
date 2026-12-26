package dev.sugawa.discordbridge.forge1710;

import dev.sugawa.discordbridge.language.Translations;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.stats.Achievement;
import net.minecraft.stats.StatisticsFile;

/** 1.7.10の獲得前イベントから, 新たに解放できる実績だけを取り出す. */
public final class LegacyAchievements {
    private LegacyAchievements() {}

    /** 新規獲得なら翻訳済みの名前, 重複または親実績が未解放ならnull. */
    public static String titleIfNew(EntityPlayerMP player, Achievement achievement, Translations translations) {
        StatisticsFile statistics = player.func_147099_x();
        if (statistics.hasAchievementUnlocked(achievement) || !statistics.canUnlockAchievement(achievement)) {
            return null;
        }
        // getDescription()はクライアント専用. 専用サーバーでも残るStatBaseの名前を使う.
        return LegacyComponentText.render(achievement.func_150951_e(), translations);
    }
}
