package dev.sugawa.discordbridge.neoforge.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** NeoForgeの標準と同じ名前と数のバックアップ. 1が最も新しい. */
final class NumberedBackup {
    private static final int MAX_BACKUPS = 5;
    private static final String EXTENSION = ".toml";

    private NumberedBackup() {}

    /** 古いものの番号を1つずつ上げ, fileを1番に写す. */
    static void create(Path file) throws IOException {
        for (int number = MAX_BACKUPS - 1; number > 0; number--) {
            Path backup = numbered(file, number);
            if (Files.exists(backup)) {
                Files.move(backup, numbered(file, number + 1), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.copy(file, numbered(file, 1));
    }

    private static Path numbered(Path file, int number) {
        String name = file.getFileName().toString();
        String base = name.substring(0, name.length() - EXTENSION.length());
        return file.resolveSibling(base + "-" + number + EXTENSION + ".bak");
    }
}
