package dev.sugawa.discordnotify.language;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static dev.sugawa.discordnotify.testing.TestValues.read;
import static dev.sugawa.discordnotify.testing.TestValues.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.net.Transports;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

@Timeout(10)
class LanguageServiceTest {
    private static final String JAPANESE = "{\"both\": \"日本語\", \"mod\": \"日本語\"}";
    private static final String GERMAN = "{\"both\": \"Deutsch\"}";
    private static final Map<String, Map<String, String>> MODS =
            map("ja_jp", map("mod", "Modの日本語"), "en_us", map("englishMod", "Mod English"));

    @TempDir
    private Path directory;

    private FakeAssetServer server;
    private LanguageService service;

    @BeforeEach
    void create() throws IOException {
        server = new FakeAssetServer("26.3", map("ja_jp", JAPANESE, "de_de", GERMAN));
        service = newService();
    }

    @AfterEach
    void close() {
        server.close();
    }

    @Test
    void prefersSelectedLanguageThenMods() throws Exception {
        start("ja-JP");
        assertFinds(map("both", "日本語", "mod", "Modの日本語", "english", "English", "englishMod", "Mod English"));
    }

    @Test
    void usesVanillaTranslationsWhenModsCannotBeLinked() throws Exception {
        AtomicInteger reads = new AtomicInteger();
        service = newService(code -> {
            reads.incrementAndGet();
            throw new NoSuchMethodError("loader api");
        });
        start("ja_jp");
        assertFinds(map("both", "日本語", "english", "English"));
        assertEquals(1, reads.get());
    }

    @Test
    void downloadsOnlyOnce() throws Exception {
        start("ja_jp");
        int requests = server.requests.get();
        service = newService();
        start("ja_jp");
        assertFinds(map("both", "日本語"));
        assertEquals(requests, server.requests.get());
        assertEquals(Arrays.asList("ja_jp.json"), cachedFiles());
    }

    @Test
    void replacesBrokenCache() throws Exception {
        Path file = Files.createDirectories(cache()).resolve("ja_jp.json");
        write(file, JAPANESE.substring(0, 20));
        start("ja_jp");
        assertFinds(map("both", "日本語"));
        assertEquals(JAPANESE, read(file));
    }

    @Test
    void usesEnglishWhenHashDiffers() throws Exception {
        server.corrupt(JAPANESE);
        start("ja_jp");
        assertFinds(map("both", "English", "mod", "English"));
        assertEquals(Collections.emptyList(), cachedFiles());
    }

    @Test
    void loadsSameLanguageAgainOnlyAfterFailure() throws Exception {
        server.corrupt(JAPANESE);
        start("ja_jp");
        server.restore(JAPANESE);
        service.change("ja_jp");
        awaitLoading();
        assertFinds(map("both", "日本語"));

        Translations loaded = service.current();
        service.change("ja-JP");
        assertSame(loaded, service.current());
    }

    @Test
    void usesEnglishForUnusableLanguages() throws Exception {
        start("");
        for (String language : Arrays.asList("../ja_jp", "ja/jp", "xx_xx", "en-US")) {
            service.change(language);
            awaitLoading();
            assertFinds(map("both", "English", "englishMod", "Mod English"));
        }
        assertEquals(Collections.emptyList(), cachedFiles());
    }

    @Test
    void ignoresOutdatedDownload() throws Exception {
        FakeAssetServer.Gate japanese = server.hold(JAPANESE);
        service.start(new FakeMinecraft(directory), "ja_jp");
        japanese.reached.await();
        assertFinds(map("both", "English"));
        service.change("de_de");
        while (service.current().selected().isEmpty()) {
            Thread.sleep(5);
        }
        japanese.opened.countDown();
        awaitLoading();
        assertFinds(map("both", "Deutsch"));
        assertEquals(Arrays.asList("de_de.json", "ja_jp.json"), cachedFiles());
    }

    private LanguageService newService() {
        return newService(code -> MODS.getOrDefault(code, Collections.emptyMap()));
    }

    private LanguageService newService(ModTranslations mods) {
        return new LanguageService(Transports.create(), mods, server.url("/manifest.json"), server.url("/objects/"));
    }

    private void start(String language) throws InterruptedException {
        service.start(new FakeMinecraft(directory), language);
        awaitLoading();
    }

    private static void awaitLoading() throws InterruptedException {
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            if (thread.getName().equals("DiscordNotify-Language")) {
                thread.join();
            }
        }
    }

    private void assertFinds(Map<String, String> expected) {
        expected.forEach(
                (key, text) -> assertEquals(text, service.current().find(key).orElse(null), key));
    }

    private Path cache() {
        return directory.resolve("discordnotify/lang/26.3");
    }

    private List<String> cachedFiles() throws IOException {
        if (!Files.exists(cache())) {
            return Collections.emptyList();
        }
        try (Stream<Path> files = Files.list(cache())) {
            return files.map(file -> file.getFileName().toString()).sorted().collect(Collectors.toList());
        }
    }

    private static final class FakeMinecraft implements MinecraftAccess {
        private final Path serverDirectory;

        FakeMinecraft(Path serverDirectory) {
            this.serverDirectory = serverDirectory;
        }

        @Override
        public Path serverDirectory() {
            return serverDirectory;
        }

        @Override
        public LanguageFormat languageFormat() {
            return new JsonFormat();
        }

        @Override
        public String version() {
            return "26.3";
        }

        @Override
        public InputStream openEnglish() {
            String json = "{\"both\": \"English\", \"mod\": \"English\", \"english\": \"English\"}";
            return new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void broadcast(ChatLine line) {}
    }
}
