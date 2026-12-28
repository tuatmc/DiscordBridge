package dev.sugawa.discordnotify.language;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Vanilla translations of one Minecraft version. */
final class VanillaLanguages {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private final AssetDownloader downloader;
    private final LanguageCache cache;
    private final LanguageFormat format;
    private final String version;

    /** Takes the source, the cache, and the format and the name of the version. */
    VanillaLanguages(AssetDownloader downloader, LanguageCache cache, LanguageFormat format, String version) {
        this.downloader = downloader;
        this.cache = cache;
        this.format = format;
        this.version = version;
    }

    /** Reads from the cache, or downloads and saves. Empty if Minecraft does not have the language. */
    Optional<Map<String, String>> load(String code) throws IOException {
        Optional<Map<String, String>> cached = cache.read(code);
        return cached.isPresent() ? cached : download(code);
    }

    private Optional<Map<String, String>> download(String code) throws IOException {
        Optional<byte[]> file = downloader.download(version, assetNames(code));
        if (!file.isPresent()) {
            return Optional.empty();
        }
        Map<String, String> translations = format.parse(new ByteArrayInputStream(file.get()));
        save(code, file.get());
        return Optional.of(translations);
    }

    private List<String> assetNames(String code) {
        return format.fileNames(code).stream()
                .map(name -> "minecraft/lang/" + name)
                .collect(Collectors.toList());
    }

    private void save(String code, byte[] file) {
        try {
            cache.write(code, file);
        } catch (IOException e) {
            LOGGER.warn("Could not save the language {}", code, e);
        }
    }
}
