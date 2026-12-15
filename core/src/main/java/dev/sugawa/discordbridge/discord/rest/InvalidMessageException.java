package dev.sugawa.discordbridge.discord.rest;

/** 送れないメッセージ. 文はログに出すので, トークンや設定の値を入れない. */
final class InvalidMessageException extends Exception {
    private static final long serialVersionUID = 1L;

    /** 理由だけを持つ. */
    InvalidMessageException(String message) {
        super(message);
    }
}
