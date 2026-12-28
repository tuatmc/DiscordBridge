package dev.sugawa.discordnotify.command;

import java.util.List;
import java.util.Optional;

/** The discordnotify command. */
public interface CommandService {
    /** The permission level that commands need. 3 before the config is loaded. */
    int requiredLevel();

    /** What to show if players may not use bottoken. Empty if they may. They may not before the config is loaded. */
    Optional<CommandResult> botTokenRefusalForPlayers();

    /** Names of the commands that help can describe. */
    List<String> helpTopics();

    /** Types that message takes. */
    List<String> messageTypes();

    /** Lists the commands. */
    CommandResult help();

    /** Describes a command. */
    CommandResult help(String topic);

    /** Changes the language of the notifications. */
    CommandResult setLanguage(String language);

    /** Changes the bot token. The result does not contain it. */
    CommandResult setBotToken(String token);

    /** Removes the bot token. */
    CommandResult removeBotToken();

    /** Changes the channel of the notifications. */
    CommandResult setChannel(String channelId);

    /** Shows the channel of the notifications. */
    CommandResult getChannel();

    /** Removes the channel of the notifications. */
    CommandResult removeChannel();

    /** Loads the config again. */
    CommandResult reload();

    /** Shows whether a notification is enabled. */
    CommandResult getMessage(String type);

    /** Enables or disables a notification. */
    CommandResult setMessage(String type, boolean enabled);
}
