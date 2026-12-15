package dev.sugawa.discordbridge.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import dev.sugawa.discordbridge.command.CommandService;
import net.minecraft.commands.CommandSourceStack;

/** discordbridgeコマンドの登録. 今は空の実装. */
public final class BridgeCommands {
    private BridgeCommands() {}

    /** コマンドを登録する. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandService commands) {}
}
