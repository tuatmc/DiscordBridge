package dev.sugawa.discordnotify.neoforge.config;

import java.io.IOException;

/** Writing failed, and the previous content could not be restored. */
final class ContentLostException extends IOException {
    private static final long serialVersionUID = 1L;

    /** Takes the reason why writing failed. */
    ContentLostException(IOException cause) {
        super(cause + ". The file is now broken and its previous content is lost", cause);
    }
}
