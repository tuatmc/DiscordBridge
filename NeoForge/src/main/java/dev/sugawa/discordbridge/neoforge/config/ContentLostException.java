package dev.sugawa.discordbridge.neoforge.config;

import java.io.IOException;

/** 上書きに失敗し, 元の内容にも戻せなかった. */
final class ContentLostException extends IOException {
    private static final long serialVersionUID = 1L;

    /** 上書きに失敗した原因を渡す. */
    ContentLostException(IOException cause) {
        super(cause + ". The file is now broken and its previous content is lost", cause);
    }
}
