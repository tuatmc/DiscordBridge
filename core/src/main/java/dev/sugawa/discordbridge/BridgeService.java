package dev.sugawa.discordbridge;

import com.google.gson.JsonObject;
import dev.sugawa.discordbridge.command.BridgeCommandService;
import dev.sugawa.discordbridge.command.BridgeControl;
import dev.sugawa.discordbridge.command.CommandService;
import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.config.NotificationType;
import dev.sugawa.discordbridge.discord.incoming.IncomingMessageFormatter;
import dev.sugawa.discordbridge.language.LanguageService;
import dev.sugawa.discordbridge.language.Translations;
import dev.sugawa.discordbridge.notification.NotificationRenderer;
import dev.sugawa.discordbridge.notification.PlayerInfo;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import dev.sugawa.discordbridge.platform.MinecraftAccess;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** DiscordBridgeの本体. サーバースレッドから使う. */
public final class BridgeService implements DiscordBridge, BridgeControl {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final URI DISCORD_API = URI.create("https://discord.com/api/v10");

    private final ConfigProvider configProvider;
    private final LanguageService language;
    private final DiscordLink discord;
    private final CommandService commands = new BridgeCommandService(this);
    private volatile MinecraftAccess minecraft;
    private volatile ConfigValues config;
    private boolean running;

    /** ランタイムの実装を受け取る. */
    public BridgeService(ConfigProvider config, ModTranslations modTranslations) {
        this(config, modTranslations, DISCORD_API);
    }

    /** DiscordのAPIのURLを変える. */
    BridgeService(ConfigProvider config, ModTranslations modTranslations, URI discordApi) {
        HttpClient http = HttpClient.newHttpClient();
        this.configProvider = config;
        this.language = new LanguageService(http, modTranslations);
        this.discord = new DiscordLink(http, discordApi, this::receive);
    }

    @Override
    public void start(MinecraftAccess minecraft) {
        this.minecraft = minecraft;
        try {
            apply(configProvider.load());
        } catch (ConfigException e) {
            LOGGER.error(
                    "DiscordBridge did not start. {}. Fix the file, then run \"discordbridge reload\".",
                    e.getMessage());
        }
    }

    @Override
    public void serverStarted() {
        running = true;
        if (config != null) {
            discord.connect(config);
            send(NotificationType.SERVER_START, Map.of());
        }
    }

    @Override
    public void stop() {
        boolean wasRunning = running;
        running = false;
        if (wasRunning && config != null) {
            discord.closeWith(config, NotificationType.SERVER_STOP);
        } else {
            discord.close();
        }
    }

    @Override
    public void playerJoined(PlayerInfo player) {
        send(NotificationType.PLAYER_JOIN, NotificationRenderer.playerVariables(player));
    }

    @Override
    public void playerLeft(PlayerInfo player) {
        send(NotificationType.PLAYER_LEAVE, NotificationRenderer.playerVariables(player));
    }

    @Override
    public void playerChatted(PlayerInfo player, String message) {
        send(NotificationType.CHAT, playerVariables(player, "message", message));
    }

    @Override
    public void advancementEarned(PlayerInfo player, String advancementTitle) {
        send(NotificationType.ADVANCEMENT, playerVariables(player, "advancementTitle", advancementTitle));
    }

    @Override
    public void playerDied(PlayerInfo player, String deathMessage) {
        send(NotificationType.DEATH, playerVariables(player, "deathMessage", deathMessage));
    }

    @Override
    public Translations translations() {
        return language.current();
    }

    @Override
    public CommandService commands() {
        return commands;
    }

    @Override
    public Optional<ConfigValues> config() {
        return Optional.ofNullable(config);
    }

    @Override
    public void reload() throws ConfigException {
        apply(configProvider.load(), true);
        send(NotificationType.BOTRELOAD, Map.of());
    }

    @Override
    public void update(List<ConfigChange<?>> changes) throws ConfigException {
        apply(configProvider.update(changes));
        send(NotificationType.BOTRELOAD, Map.of());
    }

    @Override
    public void remove(ConfigItem<String> item) throws ConfigException {
        ConfigValues previous = config == null ? configProvider.load() : config;
        ConfigValues updated = configProvider.update(List.of(new ConfigChange<>(item, "")));
        send(previous, NotificationType.BOTRELOAD, Map.of());
        apply(updated);
    }

    @Override
    public Optional<String> channelName(String channelId) {
        return discord.names().channel(channelId);
    }

    private void apply(ConfigValues values) {
        apply(values, false);
    }

    private void apply(ConfigValues values, boolean reloadLanguage) {
        boolean first = config == null;
        config = values;
        if (first) {
            language.start(minecraft, values.get(ConfigItems.LANGUAGE));
        } else if (reloadLanguage) {
            language.reload(values.get(ConfigItems.LANGUAGE));
        } else {
            language.change(values.get(ConfigItems.LANGUAGE));
        }
        if (running) {
            discord.connect(values);
        }
    }

    /** Gatewayのスレッドから呼ばれる. */
    private void receive(JsonObject message, String selfUserId) {
        IncomingMessageFormatter.format(message, selfUserId, discord.names(), config)
                .ifPresent(minecraft::broadcast);
    }

    private void send(NotificationType type, Map<String, String> variables) {
        if (config != null) {
            send(config, type, variables);
        }
    }

    private void send(ConfigValues values, NotificationType type, Map<String, String> variables) {
        if (running) {
            discord.send(values, type, variables);
        }
    }

    private static Map<String, String> playerVariables(PlayerInfo player, String name, String value) {
        Map<String, String> variables = new HashMap<>(NotificationRenderer.playerVariables(player));
        variables.put(name, value);
        return variables;
    }
}
