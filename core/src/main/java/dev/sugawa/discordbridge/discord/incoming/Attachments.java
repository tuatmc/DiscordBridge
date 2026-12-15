package dev.sugawa.discordbridge.discord.incoming;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** メッセージの添付ファイル. */
final class Attachments {
    private static final String DEFAULT_FILE_NAME = "attachment";

    private Attachments() {}

    /** 添付のうちURLがhttpかhttpsとして読めるものだけを返す. */
    static List<ChatLine.Attachment> parse(JsonObject message) {
        List<ChatLine.Attachment> attachments = new ArrayList<>();
        for (JsonObject attachment : JsonFields.objects(message, "attachments")) {
            Optional<URI> url = JsonFields.string(attachment, "url").flatMap(Attachments::webUri);
            url.ifPresent(uri -> attachments.add(new ChatLine.Attachment(fileName(attachment), uri)));
        }
        return attachments;
    }

    private static String fileName(JsonObject attachment) {
        String name =
                JsonFields.string(attachment, "filename").map(ChatText::clean).orElse("");
        return name.isBlank() ? DEFAULT_FILE_NAME : name;
    }

    private static Optional<URI> webUri(String text) {
        try {
            URI uri = new URI(text);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            boolean web = scheme.equals("http") || scheme.equals("https");
            return web && uri.getHost() != null ? Optional.of(uri) : Optional.empty();
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }
}
