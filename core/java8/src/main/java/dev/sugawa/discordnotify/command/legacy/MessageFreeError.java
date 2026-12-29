package dev.sugawa.discordnotify.command.legacy;

/** Makes errors safe to log. Their messages can contain the token. */
public final class MessageFreeError {
    private MessageFreeError() {}

    /** Keeps only the types and places. */
    public static Throwable of(Throwable error) {
        Throwable cause = error.getCause() == null ? null : of(error.getCause());
        Throwable safe = new Throwable(error.getClass().getName(), cause);
        safe.setStackTrace(error.getStackTrace());
        return safe;
    }
}
