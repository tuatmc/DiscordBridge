package dev.sugawa.discordnotify.discord.rest;

/** A message that cannot be sent. Its text is logged, so it never contains the token or settings. */
final class InvalidMessageException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Holds only a reason. */
    InvalidMessageException(String message) {
        super(message);
    }
}
