package dev.sugawa.discordbridge.minecraft.version;

import java.net.URI;
import net.minecraft.network.chat.ClickEvent;

/** URLを開くクリックイベント. */
public final class OpenUrlEvents {
    private OpenUrlEvents() {}

    /** クリックで url を開く. */
    public static ClickEvent create(URI url) {
        return new ClickEvent(ClickEvent.Action.OPEN_URL, url.toString());
    }
}
