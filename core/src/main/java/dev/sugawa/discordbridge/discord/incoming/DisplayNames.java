package dev.sugawa.discordbridge.discord.incoming;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Discordのユーザーの表示名. サーバーでのニックネーム, グローバル名, ユーザー名の順. */
final class DisplayNames {
    private static final String UNKNOWN = "unknown";

    private DisplayNames() {}

    /** メッセージを送った人の表示名. */
    static String author(JsonObject message, JsonObject author) {
        return of(author, JsonFields.object(message, "member"));
    }

    /** メンションされたユーザーのIDから表示名への表. */
    static Map<String, String> mentioned(JsonObject message) {
        Map<String, String> names = new HashMap<>();
        for (JsonObject user : JsonFields.objects(message, "mentions")) {
            JsonFields.string(user, "id").ifPresent(id -> names.put(id, of(user, JsonFields.object(user, "member"))));
        }
        return names;
    }

    private static String of(JsonObject user, Optional<JsonObject> member) {
        return member.flatMap(m -> nonBlank(m, "nick"))
                .or(() -> nonBlank(user, "global_name"))
                .or(() -> nonBlank(user, "username"))
                .orElse(UNKNOWN);
    }

    private static Optional<String> nonBlank(JsonObject object, String key) {
        return JsonFields.string(object, key).filter(value -> !value.isBlank());
    }
}
