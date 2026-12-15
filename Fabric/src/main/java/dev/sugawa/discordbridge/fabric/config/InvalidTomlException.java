package dev.sugawa.discordbridge.fabric.config;

/** Configのtomlとして使えない内容. トークンを含みうるので, Night Configの例外は持たせない. */
final class InvalidTomlException extends Exception {
    private static final long serialVersionUID = 1L;

    /** トークンを含まない理由を渡す. */
    InvalidTomlException(String message) {
        super(message);
    }
}
