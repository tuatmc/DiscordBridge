package dev.sugawa.discordnotify.discord.incoming;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.util.Texts;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Display names of Discord users: the nickname on the server, else the global name, else the username. */
final class DisplayNames {
    private static final String UNKNOWN = "unknown";

    private DisplayNames() {}

    /** The display name of the author. */
    static String author(JsonObject message, JsonObject author) {
        return of(author, JsonFields.object(message, "member"));
    }

    /** Maps the IDs of mentioned users to display names. */
    static Map<String, String> mentioned(JsonObject message) {
        Map<String, String> names = new HashMap<>();
        for (JsonObject user : JsonFields.objects(message, "mentions")) {
            JsonFields.string(user, "id").ifPresent(id -> names.put(id, of(user, JsonFields.object(user, "member"))));
        }
        return names;
    }

    private static String of(JsonObject user, Optional<JsonObject> member) {
        Optional<String> name = member.flatMap(m -> nonBlank(m, "nick"));
        if (!name.isPresent()) {
            name = nonBlank(user, "global_name");
        }
        return name.isPresent() ? name.get() : nonBlank(user, "username").orElse(UNKNOWN);
    }

    private static Optional<String> nonBlank(JsonObject object, String key) {
        return JsonFields.string(object, key).filter(value -> !Texts.isBlank(value));
    }
}
