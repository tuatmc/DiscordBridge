package dev.sugawa.discordbridge.platform;

import dev.sugawa.discordbridge.discord.incoming.ChatLine;
import dev.sugawa.discordbridge.language.LanguageFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/** coreから使うMinecraftのサーバーの機能. */
public interface MinecraftAccess {
    /** Minecraftのバージョン. */
    String version();

    /** サーバーのディレクトリ. */
    Path serverDirectory();

    /** サーバーのjarの英語リソース. 形式はlanguageFormatで指定する. */
    InputStream openEnglish() throws IOException;

    /** バニラの英語リソースとダウンロードする言語ファイルの形式. */
    default LanguageFormat languageFormat() {
        return LanguageFormat.JSON;
    }

    /** 全員のチャットに表示する. どのスレッドから呼んでもよい. */
    void broadcast(ChatLine line);
}
