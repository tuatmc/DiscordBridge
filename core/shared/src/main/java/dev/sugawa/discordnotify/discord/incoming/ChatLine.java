package dev.sugawa.discordnotify.discord.incoming;

import java.net.URI;
import java.util.List;
import java.util.Objects;

/** A line for the Minecraft chat. */
public final class ChatLine {
    private final String text;
    private final List<Attachment> attachments;

    /** Takes the text and what to link after it. */
    public ChatLine(String text, List<Attachment> attachments) {
        this.text = text;
        this.attachments = attachments;
    }

    /** The text. */
    public String text() {
        return text;
    }

    /** The attachments. */
    public List<Attachment> attachments() {
        return attachments;
    }

    /** An attachment. */
    public static final class Attachment {
        private final String fileName;
        private final URI url;

        /** Takes the name to show and the URL to open. */
        public Attachment(String fileName, URI url) {
            this.fileName = fileName;
            this.url = url;
        }

        /** The file name. */
        public String fileName() {
            return fileName;
        }

        /** The URL. */
        public URI url() {
            return url;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Attachment
                    && fileName.equals(((Attachment) other).fileName)
                    && url.equals(((Attachment) other).url);
        }

        @Override
        public int hashCode() {
            return Objects.hash(fileName, url);
        }

        @Override
        public String toString() {
            return "Attachment[fileName=" + fileName + ", url=" + url + "]";
        }
    }
}
