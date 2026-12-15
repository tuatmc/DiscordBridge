package dev.sugawa.discordbridge.minecraft.version;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;

/** 権限レベルの判定. */
public final class PermissionLevels {
    private PermissionLevels() {}

    /** 権限レベルがlevel以上か. */
    public static boolean has(CommandSourceStack source, int level) {
        return source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level)));
    }
}
