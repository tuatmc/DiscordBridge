package dev.sugawa.discordnotify.mixin;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Opens the method that parses the commands of a player. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerInvoker {
    /** Parses a command with the player as its source. */
    @Invoker("parseCommand")
    ParseResults<CommandSourceStack> discordnotify$parseCommand(String command);
}
