package dev.sugawa.discordnotify.minecraft.version;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;

/** Checks permission levels. */
public final class PermissionLevels {
    private PermissionLevels() {}

    /** Does the source have at least this level? */
    public static boolean has(CommandSourceStack source, int level) {
        return source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level)));
    }
}
