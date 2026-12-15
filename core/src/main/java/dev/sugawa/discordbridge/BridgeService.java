package dev.sugawa.discordbridge;

import dev.sugawa.discordbridge.command.BridgeControl;
import dev.sugawa.discordbridge.command.CommandService;
import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.language.Translations;
import dev.sugawa.discordbridge.notification.PlayerInfo;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import dev.sugawa.discordbridge.platform.MinecraftAccess;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** DiscordBridgeの本体. 今は空の実装. */
public final class BridgeService implements DiscordBridge, BridgeControl {
    /** ランタイムの実装を受け取る. */
    public BridgeService(ConfigProvider config, ModTranslations modTranslations) {}

    @Override
    public void start(MinecraftAccess minecraft) {}

    @Override
    public void serverStarted() {}

    @Override
    public void stop() {}

    @Override
    public void playerJoined(PlayerInfo player) {}

    @Override
    public void playerLeft(PlayerInfo player) {}

    @Override
    public void playerChatted(PlayerInfo player, String message) {}

    @Override
    public void advancementEarned(PlayerInfo player, String advancementTitle) {}

    @Override
    public void playerDied(PlayerInfo player, String deathMessage) {}

    @Override
    public Translations translations() {
        return new Translations(Map.of(), Map.of());
    }

    @Override
    public CommandService commands() {
        throw new UnsupportedOperationException("Commands are not implemented yet");
    }

    @Override
    public Optional<ConfigValues> config() {
        return Optional.empty();
    }

    @Override
    public void reload() {}

    @Override
    public void update(List<ConfigChange<?>> changes) {}

    @Override
    public void remove(ConfigItem<String> item) {}

    @Override
    public Optional<String> channelName(String channelId) {
        return Optional.empty();
    }
}
