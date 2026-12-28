package dev.sugawa.discordnotify.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.sugawa.discordnotify.discord.incoming.ChatLine;

/** Turns a line for the chat into the JSON of a chat component, which every Minecraft can read. */
public final class ChatLineJson {
    private ChatLineJson() {}

    /** The text, followed by a [file name] for each attachment that opens its URL. */
    public static String write(ChatLine line) {
        JsonObject component = text(stripTrailing(line.text()));
        // Minecraft refuses an empty array
        if (!line.attachments().isEmpty()) {
            component.add("extra", links(line));
        }
        return component.toString();
    }

    private static JsonArray links(ChatLine line) {
        JsonArray links = new JsonArray();
        for (ChatLine.Attachment attachment : line.attachments()) {
            links.add(new JsonPrimitive(" "));
            links.add(link(attachment));
        }
        return links;
    }

    private static JsonObject link(ChatLine.Attachment attachment) {
        JsonObject click = new JsonObject();
        click.addProperty("action", "open_url");
        click.addProperty("value", attachment.url().toString());
        JsonObject link = text("[" + attachment.fileName() + "]");
        link.add("clickEvent", click);
        return link;
    }

    private static JsonObject text(String text) {
        JsonObject component = new JsonObject();
        component.addProperty("text", text);
        return component;
    }

    private static String stripTrailing(String text) {
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }
}
