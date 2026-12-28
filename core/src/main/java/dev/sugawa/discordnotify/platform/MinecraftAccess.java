package dev.sugawa.discordnotify.platform;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/** coreから使うMinecraftのサーバーの機能. */
public interface MinecraftAccess {
    /** Minecraftのバージョン. */
    String version();

    /** サーバーのディレクトリ. */
    Path serverDirectory();

    /** サーバーのjarの assets/minecraft/lang/en_us.json. */
    InputStream openEnglish() throws IOException;

    /** 全員のチャットに表示する. どのスレッドから呼んでもよい. */
    void broadcast(ChatLine line);
}
