package dev.sugawa.discordbridge.language;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1つのMinecraftのバージョンの, バニラの翻訳. */
final class VanillaLanguages {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final AssetDownloader downloader;
    private final LanguageCache cache;
    private final String version;
    private final LanguageFormat format;

    /** 取得元とキャッシュを受け取る. */
    VanillaLanguages(AssetDownloader downloader, LanguageCache cache, String version) {
        this(downloader, cache, version, LanguageFormat.JSON);
    }

    /** 旧形式を扱う場合は形式を明示する. */
    VanillaLanguages(AssetDownloader downloader, LanguageCache cache, String version, LanguageFormat format) {
        this.downloader = downloader;
        this.cache = cache;
        this.version = version;
        this.format = format;
    }

    /** キャッシュから読み, 無ければ取得して保存する. Minecraftに無い言語なら空. */
    Optional<Map<String, String>> load(String code) throws IOException {
        Optional<Map<String, String>> cached = cache.read(code);
        return cached.isPresent() ? cached : download(code);
    }

    private Optional<Map<String, String>> download(String code) throws IOException {
        Optional<byte[]> json = downloader.download(version, "minecraft/lang/" + format.resourceName(code));
        if (json.isEmpty()) {
            return Optional.empty();
        }
        Map<String, String> translations = LanguageFiles.parse(new ByteArrayInputStream(json.get()), format);
        save(code, json.get());
        return Optional.of(translations);
    }

    private void save(String code, byte[] json) {
        try {
            cache.write(code, json);
        } catch (IOException e) {
            LOGGER.warn("Could not save the language {}", code, e);
        }
    }
}
