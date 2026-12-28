package dev.sugawa.discordnotify.config.toml;

import static dev.sugawa.discordnotify.testing.TestValues.read;
import static dev.sugawa.discordnotify.testing.TestValues.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InPlaceWriterTest {
    @TempDir
    private Path directory;

    @Test
    void restoresOriginalWhenWriteFails() throws Exception {
        Path path = write(directory.resolve("file"), "original");
        try (RandomAccessFile file = new FailingFile(path)) {
            byte[] content = "shorter".getBytes(StandardCharsets.UTF_8);
            assertThrows(IOException.class, () -> InPlaceWriter.overwrite(file, content));
        }
        assertEquals("original", read(path));
    }

    private static final class FailingFile extends RandomAccessFile {
        FailingFile(Path path) throws IOException {
            super(path.toFile(), "rw");
        }

        @Override
        public void write(byte[] bytes) throws IOException {
            super.write(bytes, 0, 3);
            throw new IOException("no space");
        }
    }
}
