package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Gatewayのイベントから作る名前の表. スレッドはチャンネルとして扱う. */
final class NameTable implements DiscordNames {
    /** Botが見られないチャンネル. 名前は伏せられている. */
    private static final long CHANNEL_OBFUSCATED = 1 << 17;

    private final Map<String, GuildNames> guilds = new ConcurrentHashMap<>();

    @Override
    public Optional<String> guild(String guildId) {
        return Optional.ofNullable(guilds.get(guildId)).map(guild -> guild.name);
    }

    @Override
    public Optional<String> channel(String channelId) {
        return find(guild -> guild.channels.get(channelId));
    }

    @Override
    public Optional<String> role(String roleId) {
        return find(guild -> guild.roles.get(roleId));
    }

    /** イベントを反映する. 名前に関わらないイベントは無視する. */
    void apply(String event, JsonObject data) {
        switch (event) {
            case "READY" -> keepOnly(JsonFields.objects(data, "guilds"));
            case "GUILD_CREATE" -> addGuild(data);
            case "GUILD_UPDATE" -> renameGuild(data);
            case "GUILD_DELETE" -> removeGuild(data);
            case "CHANNEL_CREATE", "CHANNEL_UPDATE", "THREAD_CREATE", "THREAD_UPDATE" ->
                withGuild(data, guild -> putChannel(guild, data));
            case "CHANNEL_DELETE", "THREAD_DELETE" ->
                withGuild(data, guild -> JsonFields.text(data, "id").ifPresent(guild.channels::remove));
            case "THREAD_LIST_SYNC" -> withGuild(data, guild -> putChannels(guild, data, "threads"));
            case "GUILD_ROLE_CREATE", "GUILD_ROLE_UPDATE" ->
                withGuild(data, guild -> put(guild.roles, JsonFields.object(data, "role")));
            case "GUILD_ROLE_DELETE" ->
                withGuild(data, guild -> JsonFields.text(data, "role_id").ifPresent(guild.roles::remove));
            default -> {}
        }
    }

    private void keepOnly(List<JsonObject> joinedGuilds) {
        Set<String> ids = joinedGuilds.stream()
                .flatMap(guild -> JsonFields.text(guild, "id").stream())
                .collect(Collectors.toSet());
        guilds.keySet().retainAll(ids);
    }

    private void addGuild(JsonObject data) {
        if (isUnavailable(data)) {
            return;
        }
        GuildNames guild = new GuildNames();
        guild.name = JsonFields.text(data, "name").orElse(null);
        putChannels(guild, data, "channels");
        putChannels(guild, data, "threads");
        JsonFields.objects(data, "roles").forEach(role -> put(guild.roles, role));
        JsonFields.text(data, "id").ifPresent(id -> guilds.put(id, guild));
    }

    private void renameGuild(JsonObject data) {
        JsonFields.text(data, "id")
                .map(guilds::get)
                .ifPresent(guild -> JsonFields.text(data, "name").ifPresent(name -> guild.name = name));
    }

    private void removeGuild(JsonObject data) {
        if (!isUnavailable(data)) {
            JsonFields.text(data, "id").ifPresent(guilds::remove);
        }
    }

    private static boolean isUnavailable(JsonObject guild) {
        return JsonFields.flag(guild, "unavailable");
    }

    private void withGuild(JsonObject data, Consumer<GuildNames> change) {
        JsonFields.text(data, "guild_id").map(guilds::get).ifPresent(change);
    }

    private static void putChannels(GuildNames guild, JsonObject data, String key) {
        JsonFields.objects(data, key).forEach(channel -> putChannel(guild, channel));
    }

    private static void putChannel(GuildNames guild, JsonObject channel) {
        if (isObfuscated(channel)) {
            JsonFields.text(channel, "id").ifPresent(guild.channels::remove);
        } else {
            put(guild.channels, channel);
        }
    }

    private static boolean isObfuscated(JsonObject channel) {
        return JsonFields.text(channel, "flags")
                .filter(flags -> (Long.parseLong(flags) & CHANNEL_OBFUSCATED) != 0)
                .isPresent();
    }

    private static void put(Map<String, String> names, JsonObject entry) {
        JsonFields.text(entry, "id")
                .ifPresent(id -> JsonFields.text(entry, "name").ifPresent(name -> names.put(id, name)));
    }

    private Optional<String> find(Function<GuildNames, String> lookup) {
        return guilds.values().stream().map(lookup).filter(Objects::nonNull).findFirst();
    }

    private static final class GuildNames {
        private final Map<String, String> channels = new ConcurrentHashMap<>();
        private final Map<String, String> roles = new ConcurrentHashMap<>();
        private volatile String name;
    }
}
