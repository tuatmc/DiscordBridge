package dev.sugawa.discordbridge.minecraft.version;

import net.minecraft.commands.CommandSourceStack;

/** 権限レベルの判定. */
public final class PermissionLevels {
    private PermissionLevels() {}

    /** 権限レベルがlevel以上か. */
    public static boolean has(CommandSourceStack source, int level) {
        return source.hasPermission(level);
    }
}
