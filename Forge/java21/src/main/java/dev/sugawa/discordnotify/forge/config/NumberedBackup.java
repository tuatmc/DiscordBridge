package dev.sugawa.discordnotify.forge.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Backups with the names that Forge gives (ConfigFileTypeHandler.backUpConfig), which ignores failures itself. */
final class NumberedBackup {
    private static final int MAX_BACKUPS = 5;

    private NumberedBackup() {}

    /** Moves the older ones up and copies the file to number 1. Does nothing if number 1 has the same content. */
    static Path create(Path file) throws IOException {
        Path newest = numbered(file, 1);
        if (Files.exists(newest) && Files.mismatch(file, newest) == -1) {
            return newest;
        }
        freeNumber(file, 1);
        return Files.copy(file, newest);
    }

    /** Moves only the backups up to the first free number. */
    private static void freeNumber(Path file, int number) throws IOException {
        Path backup = numbered(file, number);
        if (number < MAX_BACKUPS && Files.exists(backup)) {
            freeNumber(file, number + 1);
            Files.move(backup, numbered(file, number + 1), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Says where the newest backup is. Empty if there is none. */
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
