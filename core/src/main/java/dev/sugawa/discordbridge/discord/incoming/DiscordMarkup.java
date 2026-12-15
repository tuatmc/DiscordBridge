package dev.sugawa.discordbridge.discord.incoming;

import dev.sugawa.discordbridge.discord.gateway.DiscordNames;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Discordのメンション, 絵文字, 時刻, チャンネルのリンクを表示名にする. 時刻はstyleによらずUTCの日時にする. 本文を1回だけ走査する. */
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

    /** users はメンションされたユーザーのIDから表示名への表. */
    DiscordMarkup(Map<String, String> users, DiscordNames names) {
        this.users = users;
        this.names = names;
    }

    /** content 中の記法を置き換える. 置き換えた結果は走査し直さない. 分からないIDはそのまま残す. */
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
        if (guild.isEmpty() && channel.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(guild.orElse(guildId) + " > #" + channel.orElse(channelId));
    }

    private static Optional<String> nameOf(Function<String, Optional<String>> lookup, String id) {
        return lookup.apply(id).filter(name -> !name.isBlank());
    }

    private static Optional<String> timestamp(String seconds) {
        long value = Long.parseLong(seconds);
        if (Math.abs(value) > MAX_SECONDS) {
            return Optional.empty();
        }
        return Optional.of(DATE_TIME.format(Instant.ofEpochSecond(value)));
    }
}
