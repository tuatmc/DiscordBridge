package dev.sugawa.discordbridge.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Forge版のエントリーポイント. */
@Mod("discordbridge")
public final class DiscordBridgeForge {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    /** 専用サーバーでだけ動かす. */
    public DiscordBridgeForge() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            LOGGER.info("DiscordBridge loaded");
        }
    }
}
