package dev.sugawa.discordbridge.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForge版のエントリーポイント. 専用サーバーでだけ読み込まれる. */
@Mod(value = "discordbridge", dist = Dist.DEDICATED_SERVER)
public final class DiscordBridgeNeoForge {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    /** Modが読み込まれたことをログに出す. */
    public DiscordBridgeNeoForge() {
        LOGGER.info("DiscordBridge loaded");
    }
}
