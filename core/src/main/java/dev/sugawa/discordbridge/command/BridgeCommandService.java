package dev.sugawa.discordbridge.command;

import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** 入力を調べてBridgeControlを操作し, 結果を英語の文にする. */
public final class BridgeCommandService implements CommandService {
    private static final String NOT_LOADED = "DiscordBridge is not running because its config file is not loaded.";

    private final BridgeControl control;

    /** 操作の対象を受け取る. */
    public BridgeCommandService(BridgeControl control) {
        this.control = control;
    }

    @Override
    public int requiredLevel() {
        return control.config()
                .map(config -> config.get(ConfigItems.OP_PERMISSION))
                .orElse(ConfigItems.OP_PERMISSION.defaultValue());
    }

    @Override
    public Optional<CommandResult> botTokenRefusalForPlayers() {
        boolean allowed = control.config()
                .map(config -> config.get(ConfigItems.ALLOW_PLAYER_SETUP_BOT_TOKEN))
                .orElse(ConfigItems.ALLOW_PLAYER_SETUP_BOT_TOKEN.defaultValue());
        return allowed
                ? Optional.empty()
                : Optional.of(failure(
                        "Players are not allowed to set or remove the Discord bot token on this server.",
                        CommandHelp.HOW_TO_ALLOW_PLAYERS));
    }

    @Override
    public List<String> helpTopics() {
        return CommandHelp.topics();
    }

    @Override
    public List<String> messageTypes() {
        return List.copyOf(ConfigItems.toggles().keySet());
    }

    @Override
    public CommandResult help() {
        return new CommandResult(true, CommandHelp.overview());
    }

    @Override
    public CommandResult help(String topic) {
        List<String> lines = CommandHelp.describe(topic.strip());
        return lines.isEmpty()
                ? failure("Unknown command. Use one of: " + String.join(", ", helpTopics()))
                : new CommandResult(true, lines);
    }

    @Override
    public CommandResult setLanguage(String language) {
        String value = language.strip();
        return setText(
                ConfigItems.LANGUAGE,
                value,
                InputFormat.LANGUAGE,
                "The language is now " + value + ".",
                "If Minecraft does not have this language, English is used.");
    }

    @Override
    public CommandResult setBotToken(String token) {
        try {
            return setText(
                    ConfigItems.BOT_TOKEN, token.strip(), InputFormat.BOT_TOKEN, "The Discord bot token has been set.");
        } catch (RuntimeException e) {
            throw withoutMessage(e);
        }
    }

    @Override
    public CommandResult removeBotToken() {
        return change(() -> control.remove(ConfigItems.BOT_TOKEN), "The Discord bot token has been removed.");
    }

    @Override
    public CommandResult setChannel(String channelId) {
        String value = channelId.strip();
        return setText(
                ConfigItems.CHANNEL_ID, value, InputFormat.CHANNEL_ID, "The Discord channel is now " + value + ".");
    }

    @Override
    public CommandResult getChannel() {
        return show(config -> describeChannel(config.get(ConfigItems.CHANNEL_ID)));
    }

    @Override
    public CommandResult removeChannel() {
        return change(() -> control.remove(ConfigItems.CHANNEL_ID), "The Discord channel has been removed.");
    }

    @Override
    public CommandResult reload() {
        try {
            control.reload();
            return success("The DiscordBridge settings have been reloaded.");
        } catch (ConfigException e) {
            return failure(
                    e.getMessage(),
                    currentState(),
                    "Fix the config file or its permissions, then run \"discordbridge reload\" again.");
        }
    }

    @Override
    public CommandResult getMessage(String type) {
        ConfigItem<Boolean> item = ConfigItems.toggles().get(type);
        return item == null ? unknownMessageType() : show(config -> type + " is " + describe(config.get(item)) + ".");
    }

    @Override
    public CommandResult setMessage(String type, boolean enabled) {
        ConfigItem<Boolean> item = ConfigItems.toggles().get(type);
        return item == null
                ? unknownMessageType()
                : change(
                        () -> control.update(List.of(new ConfigChange<>(item, enabled))),
                        type + " is now " + describe(enabled) + ".");
    }

    private CommandResult setText(ConfigItem<String> item, String value, InputFormat format, String... lines) {
        return format.matches(value)
                ? change(() -> control.update(List.of(new ConfigChange<>(item, value))), lines)
                : failure(format.advice(), "Nothing was changed.");
    }

    private CommandResult change(ConfigOperation operation, String... lines) {
        try {
            operation.run();
            return success(lines);
        } catch (ConfigException e) {
            return failure(
                    e.getMessage(),
                    currentState(),
                    "Fix the config file or its permissions and run \"discordbridge reload\", then run this command again.");
        }
    }

    private CommandResult show(Function<ConfigValues, String> describe) {
        return control.config()
                .map(config -> success(describe.apply(config)))
                .orElseGet(() -> failure(
                        NOT_LOADED,
                        "See the server log for the reason, fix the file, then run \"discordbridge reload\"."));
    }

    private String currentState() {
        return control.config().isPresent() ? "DiscordBridge keeps using the previous settings." : NOT_LOADED;
    }

    private String describeChannel(String channelId) {
        if (channelId.isEmpty()) {
            return "The Discord channel is not set. Set it with \"discordbridge channel set <channel_id>\".";
        }
        return "Discord channel: "
                + control.channelName(channelId)
                        .map(name -> "#" + name + " (" + channelId + ")")
                        .orElse(channelId);
    }

    private CommandResult unknownMessageType() {
        return failure("Unknown message type. Use one of: " + String.join(", ", messageTypes()));
    }

    /** 元の例外の文にはトークンが入りうるので, 種類と発生場所だけを残す. */
    private static RuntimeException withoutMessage(RuntimeException e) {
        RuntimeException safe = new IllegalStateException(
                "Could not set the bot token: " + e.getClass().getName());
        safe.setStackTrace(e.getStackTrace());
        return safe;
    }

    private static String describe(boolean enabled) {
        return enabled ? "enabled" : "disabled";
    }

    private static CommandResult success(String... lines) {
        return new CommandResult(true, List.of(lines));
    }

    private static CommandResult failure(String... lines) {
        return new CommandResult(false, List.of(lines));
    }

    /** Configを読み書きする操作. */
    @FunctionalInterface
    private interface ConfigOperation {
        void run() throws ConfigException;
    }
}
