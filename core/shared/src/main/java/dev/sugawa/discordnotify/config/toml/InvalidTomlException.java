package dev.sugawa.discordnotify.config.toml;

/** Content that is not a TOML config. Never holds the exception of Night Config, which can quote the token. */
final class InvalidTomlException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Takes a reason without the token. */
    InvalidTomlException(String message) {
        super(message);
    }
}
