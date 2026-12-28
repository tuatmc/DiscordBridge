package dev.sugawa.discordnotify.minecraft.version;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.net.URI;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ComponentSerialization;

/** Click events that open a URL. ClickEvent becomes an interface in 1.21.5, so the codec of the game creates them. */
public final class OpenUrlEvents {
    private OpenUrlEvents() {}

    /** Opens the URL on a click. The first event has the names until 1.21.4, the second one those from 1.21.5. */
    public static ClickEvent create(URI url) {
        JsonObject component = new JsonObject();
        component.addProperty("text", "");
        component.add("clickEvent", event("value", url));
        component.add("click_event", event("url", url));
        return ComponentSerialization.CODEC
                .parse(JsonOps.INSTANCE, component)
                .getOrThrow()
                .getStyle()
                .getClickEvent();
    }

    private static JsonObject event(String urlName, URI url) {
        JsonObject event = new JsonObject();
        event.addProperty("action", "open_url");
        event.addProperty(urlName, url.toString());
        return event;
    }
}
