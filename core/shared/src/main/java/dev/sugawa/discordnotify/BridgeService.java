package dev.sugawa.discordnotify;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.command.BridgeCommandService;
import dev.sugawa.discordnotify.command.BridgeControl;
import dev.sugawa.discordnotify.command.CommandService;
import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import dev.sugawa.discordnotify.discord.UserAgent;
import dev.sugawa.discordnotify.discord.incoming.IncomingMessageFormatter;
import dev.sugawa.discordnotify.language.LanguageService;
import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.notification.NotificationRenderer;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The core of DiscordNotify. Safe to use from any thread, because some Minecraft versions run commands on the RCON thread.
 * The lock covers the start, the stop and config changes. The other events do not wait for it.
 */
public final class BridgeService implements DiscordNotify, BridgeControl {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final URI DISCORD_API = URI.create("https://discord.com/api/v10");

    private final ConfigProvider configProvider;
    private final LanguageService language;
    private final DiscordLink discord;
    private final CommandService commands = new BridgeCommandService(this);
    private volatile MinecraftAccess minecraft;
    private volatile ConfigValues config;
    private volatile boolean running;

    /** Takes the connections, the version of the mod and what the loader provides. */
    public BridgeService(Transport transport, String modVersion, ConfigProvider config, ModTranslations translations) {
        this(transport, modVersion, config, translations, DISCORD_API);
    }

    /** Uses another URL of the Discord API. */
    BridgeService(
            Transport transport,
            String modVersion,
            ConfigProvider config,
            ModTranslations translations,
            URI discordApi) {
        this.configProvider = config;
        this.language = new LanguageService(transport, translations);
        this.discord = new DiscordLink(transport, UserAgent.of(modVersion), discordApi, this::receive);
    }

    @Override
    public synchronized void start(MinecraftAccess minecraft) {
        this.minecraft = minecraft;
        try {
            apply(configProvider.load());
        } catch (ConfigException e) {
            LOGGER.error(
                    "DiscordNotify did not start. {}. Fix the file, then run \"discordnotify reload\".",
                    e.getMessage());
        }
    }

    @Override
    public synchronized void serverStarted() {
        running = true;
        if (config != null) {
            discord.connect(config);
            send(NotificationType.SERVER_START, Collections.emptyMap());
        }
    }

    @Override
    public synchronized void stop() {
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
    public synchronized void reload() throws ConfigException {
        apply(configProvider.load());
        send(NotificationType.BOTRELOAD, Collections.emptyMap());
    }

    @Override
    public synchronized void update(List<ConfigChange<?>> changes) throws ConfigException {
        apply(configProvider.update(changes));
        send(NotificationType.BOTRELOAD, Collections.emptyMap());
    }

    @Override
    public synchronized void remove(ConfigItem<String> item) throws ConfigException {
        ConfigValues previous = config == null ? configProvider.load() : config;
        ConfigValues updated = configProvider.update(Collections.singletonList(new ConfigChange<>(item, "")));
        send(previous, NotificationType.BOTRELOAD, Collections.emptyMap());
        apply(updated);
    }

    @Override
    public Optional<String> channelName(String channelId) {
        return discord.names().channel(channelId);
    }

    private void apply(ConfigValues values) {
        boolean first = config == null;
        config = values;
        if (first) {
            language.start(minecraft, values.get(ConfigItems.LANGUAGE));
        } else {
            language.change(values.get(ConfigItems.LANGUAGE));
        }
        if (running) {
            discord.connect(values);
        }
    }

    /** Called from the gateway thread. */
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
