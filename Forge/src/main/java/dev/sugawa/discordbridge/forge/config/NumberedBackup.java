package dev.sugawa.discordbridge.forge.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Forgeの標準 (ConfigFileTypeHandler.backUpConfig) と同じ名前のバックアップ. 標準は失敗を無視するので使わない. */
final class NumberedBackup {
    private static final int MAX_BACKUPS = 5;

    private NumberedBackup() {}

    /** 古いものの番号をずらし, 1番にコピーする. 1番が同じ内容なら何もしない. */
    static Path create(Path file) throws IOException {
        Path newest = numbered(file, 1);
        if (Files.exists(newest) && Files.mismatch(file, newest) == -1) {
            return newest;
        }
        freeNumber(file, 1);
        return Files.copy(file, newest);
    }

    /** 空いている番号までのバックアップだけをずらす. */
    private static void freeNumber(Path file, int number) throws IOException {
        Path backup = numbered(file, number);
        if (number < MAX_BACKUPS && Files.exists(backup)) {
            freeNumber(file, number + 1);
            Files.move(backup, numbered(file, number + 1), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** 最も新しいバックアップの場所の説明. 無ければ空文字. */
    static String describeNewest(Path file) {
        Path newest = numbered(file, 1);
        return Files.exists(newest) ? ". The newest backup is " + newest : "";
    }

    private static Path numbered(Path file, int number) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return file.resolveSibling(name.substring(0, dot) + "-" + number + name.substring(dot) + ".bak");
    }
}
