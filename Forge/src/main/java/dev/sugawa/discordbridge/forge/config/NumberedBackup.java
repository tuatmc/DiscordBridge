package dev.sugawa.discordbridge.forge.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Forgeの標準 (ConfigFileTypeHandler.backUpConfig) と同じ名前のバックアップ. 標準は失敗を無視するので使わない. */
final class NumberedBackup {
    private static final int MAX_BACKUPS = 5;

    private NumberedBackup() {}

    /** 古いものの番号をずらし, 1番にコピーする. */
    static Path create(Path file) throws IOException {
        for (int number = MAX_BACKUPS - 1; number >= 1; number--) {
            Path backup = numbered(file, number);
            if (Files.exists(backup)) {
                Files.move(backup, numbered(file, number + 1), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        return Files.copy(file, numbered(file, 1));
    }

    private static Path numbered(Path file, int number) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return file.resolveSibling(name.substring(0, dot) + "-" + number + name.substring(dot) + ".bak");
    }
}
