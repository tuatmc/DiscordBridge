package dev.sugawa.discordnotify.minecraft.version;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;

/** Reads how an advancement is displayed. DisplayInfo becomes a record in 26.3, so its codec reads the values. */
public final class AdvancementDisplays {
    private static final String ANNOUNCE = "announce_to_chat";

    private AdvancementDisplays() {}

    /** The title. */
    public static Component title(DisplayInfo display, MinecraftServer server) {
        DynamicOps<JsonElement> ops = ops(server);
        return ComponentSerialization.CODEC
                .parse(ops, encode(display, ops).get("title"))
                .getOrThrow();
    }

    /** Is it announced in the chat? The codec leaves out the default, which is true. */
    public static boolean announcesToChat(DisplayInfo display, MinecraftServer server) {
        JsonObject values = encode(display, ops(server));
        return !values.has(ANNOUNCE) || values.get(ANNOUNCE).getAsBoolean();
    }

    private static JsonObject encode(DisplayInfo display, DynamicOps<JsonElement> ops) {
        return DisplayInfo.CODEC.encodeStart(ops, display).getOrThrow().getAsJsonObject();
    }

    private static DynamicOps<JsonElement> ops(MinecraftServer server) {
        return server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
    }
}
