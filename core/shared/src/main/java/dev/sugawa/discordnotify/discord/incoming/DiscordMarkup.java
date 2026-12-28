package dev.sugawa.discordnotify.discord.incoming;

import dev.sugawa.discordnotify.discord.gateway.DiscordNames;
import dev.sugawa.discordnotify.util.Texts;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns Discord mentions, emojis, times (always as UTC) and channel links into names. Scans the text once. */
final class DiscordMarkup {
    private static final Pattern MARKUP = Pattern.compile("<@!?(?<user>\\d{1,20})>"
            + "|<@&(?<role>\\d{1,20})>"
            + "|<#(?<channel>\\d{1,20})>"
            + "|<a?:(?<emoji>\\w{1,32}):\\d{1,20}>"
            + "|<t:(?<seconds>-?\\d{1,12})(?::[tTdDfFsSR])?>"
            + "|</(?<command>[\\p{L}\\p{N}\\p{sc=Deva}\\p{sc=Thai}\\u02bc_ -]{1,100}):\\d{1,20}>"
            + "|(?i:https?://(?:(?:ptb|canary)\\.)?discord(?:app)?\\.com/channels/)"
            + "(?<guild>\\d{1,20})/(?<linkChannel>\\d{1,20})(?:/\\d{1,20})?");
    private static final long MAX_SECONDS = 253_402_300_799L;
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final Map<String, String> users;
    private final DiscordNames names;

    /** users maps the IDs of mentioned users to display names. */
    DiscordMarkup(Map<String, String> users, DiscordNames names) {
        this.users = users;
        this.names = names;
    }

    /** Replaces markup, but not inside of replacements. Unknown IDs stay as they are. */
    String replace(String content) {
        StringBuilder replaced = new StringBuilder(content.length());
        Matcher matcher = MARKUP.matcher(content);
        int copiedUntil = 0;
        while (matcher.find()) {
            replaced.append(content, copiedUntil, matcher.start());
            replaced.append(replacement(matcher).orElse(matcher.group()));
            copiedUntil = matcher.end();
        }
        return replaced.append(content, copiedUntil, content.length()).toString();
    }

    private Optional<String> replacement(Matcher matcher) {
        if (matcher.group("user") != null) {
            return Optional.ofNullable(users.get(matcher.group("user"))).map(name -> "@" + name);
        }
        if (matcher.group("role") != null) {
            return nameOf(names::role, matcher.group("role")).map(name -> "@" + name);
        }
        if (matcher.group("channel") != null) {
            return nameOf(names::channel, matcher.group("channel")).map(name -> "#" + name);
        }
        if (matcher.group("emoji") != null) {
            return Optional.of(":" + matcher.group("emoji") + ":");
        }
        if (matcher.group("seconds") != null) {
            return timestamp(matcher.group("seconds"));
        }
        if (matcher.group("command") != null) {
            return Optional.of("/" + matcher.group("command"));
        }
        return channelLink(matcher.group("guild"), matcher.group("linkChannel"));
    }

    private Optional<String> channelLink(String guildId, String channelId) {
        Optional<String> guild = nameOf(names::guild, guildId);
        Optional<String> channel = nameOf(names::channel, channelId);
        if (!guild.isPresent() && !channel.isPresent()) {
            return Optional.empty();
        }
        return Optional.of(guild.orElse(guildId) + " > #" + channel.orElse(channelId));
    }

    private static Optional<String> nameOf(Function<String, Optional<String>> lookup, String id) {
        return lookup.apply(id).filter(name -> !Texts.isBlank(name));
    }

    private static Optional<String> timestamp(String seconds) {
        long value = Long.parseLong(seconds);
        if (Math.abs(value) > MAX_SECONDS) {
            return Optional.empty();
        }
        return Optional.of(DATE_TIME.format(Instant.ofEpochSecond(value)));
    }
}
