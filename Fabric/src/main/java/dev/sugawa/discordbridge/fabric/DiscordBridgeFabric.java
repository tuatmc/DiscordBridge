package dev.sugawa.discordbridge.fabric;

import net.fabricmc.api.DedicatedServerModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric版のエントリーポイント. */
public final class DiscordBridgeFabric implements DedicatedServerModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    @Override
    public void onInitializeServer() {
        LOGGER.info("DiscordBridge loaded");
    }
}
