package dev.sugawa.discordnotify.minecraft.version;

import java.net.URI;
import net.minecraft.network.chat.ClickEvent;

/** Click events that open a URL. */
public final class OpenUrlEvents {
    private OpenUrlEvents() {}

    /** Opens the URL on a click. */
    public static ClickEvent create(URI url) {
        return new ClickEvent.OpenUrl(url);
    }
}
