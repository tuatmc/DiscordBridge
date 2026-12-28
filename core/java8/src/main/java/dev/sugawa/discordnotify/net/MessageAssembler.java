package dev.sugawa.discordnotify.net;

import java.io.ByteArrayOutputStream;
import java.net.ProtocolException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Joins the fragments of texts. Skips binary messages, which Discord does not send. */
final class MessageAssembler {
    private ByteArrayOutputStream message;
    private boolean isText;

    /** Takes the next frame that is not a control frame. Returns the text if it is complete. */
    Optional<String> add(Frame frame) throws ProtocolException {
        boolean starts = frame.type() != Frame.CONTINUATION;
        if (starts != (message == null)) {
            throw new ProtocolException("The server mixed up the fragments of WebSocket messages");
        }
        if (starts) {
            message = new ByteArrayOutputStream(frame.data().length);
            isText = frame.type() == Frame.TEXT;
        }
        append(frame.data());
        return frame.last() ? finish() : Optional.empty();
    }

    private void append(byte[] data) throws ProtocolException {
        if (data.length > Frame.MAX_BYTES - message.size()) {
            throw new ProtocolException("The server sent a too large WebSocket message");
        }
        message.write(data, 0, data.length);
    }

    private Optional<String> finish() {
        byte[] bytes = message.toByteArray();
        message = null;
        return isText ? Optional.of(new String(bytes, StandardCharsets.UTF_8)) : Optional.empty();
    }
}
