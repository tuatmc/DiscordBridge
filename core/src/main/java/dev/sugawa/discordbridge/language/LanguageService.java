package dev.sugawa.discordbridge.language;

import dev.sugawa.discordbridge.platform.MinecraftAccess;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 通知に使う言語の翻訳を用意する. */
public final class LanguageService {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final URI VERSION_MANIFEST =
            URI.create("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
    private static final URI ASSET_OBJECTS = URI.create("https://resources.download.minecraft.net/");
    private static final String ENGLISH = "en_us";
    private static final Pattern LANGUAGE_CODE = Pattern.compile("[a-z0-9_]+");

    private final AssetDownloader downloader;
    private final ModTranslations mods;
    private VanillaLanguages vanilla;
    private Map<String, String> vanillaEnglish = Map.of();
    private long latestRequest;
    private Optional<String> activeCode = Optional.empty();
    private volatile Translations current = new Translations(Map.of(), Map.of());
    /** ローダーのAPIにつながらなかった. 直らないので, 以後はModの翻訳を読まない. */
    private volatile boolean modsUnlinkable;

    /** Mojangの配布元から取得する. */
    public LanguageService(HttpClient http, ModTranslations mods) {
        this(http, mods, VERSION_MANIFEST, ASSET_OBJECTS);
    }

    /** バージョンの一覧とアセットの配布元 (末尾は/) を指定する. */
    LanguageService(HttpClient http, ModTranslations mods, URI versionManifest, URI assetObjects) {
        this.downloader = new AssetDownloader(http, versionManifest, assetObjects);
        this.mods = mods;
    }

    /** バニラの英語を読み, 残りは言語スレッドで読み始める. */
    public void start(MinecraftAccess minecraft, String language) {
        String version = minecraft.version();
        Path cache = minecraft.serverDirectory().resolve("discordbridge/lang").resolve(version);
        LanguageFormat format = minecraft.languageFormat();
        vanilla = new VanillaLanguages(downloader, new LanguageCache(cache, format), version, format);
        vanillaEnglish = readEnglish(minecraft);
        current = new Translations(Map.of(), vanillaEnglish);
        change(language);
    }

    /** 言語を変える. startの後に呼ぶ. 読み終わるまでは英語になる. 同じ言語なら, 取得に失敗していたときだけ読み直す. */
    public void change(String language) {
        Optional<String> code = toCode(language);
        if (code.isEmpty()) {
            LOGGER.warn("Invalid language \"{}\". Using {}", language, ENGLISH);
        }
        startLoading(code.orElse(ENGLISH));
    }

    /** 同じ言語でもModと手動翻訳を読み直す. バニラの取得済みキャッシュは再利用する. */
    public synchronized void reload(String language) {
        activeCode = Optional.empty();
        change(language);
    }

    /** 今の翻訳. 待たない. */
    public Translations current() {
        return current;
    }

    private static Optional<String> toCode(String language) {
        String code = language.toLowerCase(Locale.ROOT).replace('-', '_');
        return Optional.of(code).filter(LANGUAGE_CODE.asMatchPredicate());
    }

    private static Map<String, String> readEnglish(MinecraftAccess minecraft) {
        try (InputStream json = minecraft.openEnglish()) {
            return LanguageFiles.parse(json, minecraft.languageFormat());
        } catch (IOException e) {
            LOGGER.error("Could not read {} from the Minecraft server", ENGLISH, e);
            return Map.of();
        }
    }

    private synchronized void startLoading(String code) {
        if (activeCode.equals(Optional.of(code))) {
            return;
        }
        activeCode = Optional.of(code);
        long request = ++latestRequest;
        current = new Translations(Map.of(), current.english());
        Thread thread = new Thread(() -> load(request, code), "DiscordBridge-Language");
        thread.setDaemon(true);
        thread.start();
    }

    private void load(long request, String code) {
        Map<String, String> english = withMods(vanillaEnglish, ENGLISH);
        boolean latest = publish(request, new Translations(Map.of(), english));
        if (latest && !code.equals(ENGLISH)) {
            publish(request, new Translations(loadSelected(request, code), english));
        }
    }

    private synchronized void allowRetry(long request) {
        if (request == latestRequest) {
            activeCode = Optional.empty();
        }
    }

    private synchronized boolean publish(long request, Translations translations) {
        if (request != latestRequest) {
            return false;
        }
        current = translations;
        return true;
    }

    private Map<String, String> loadSelected(long request, String code) {
        try {
            Optional<Map<String, String>> translations = vanilla.load(code);
            if (translations.isPresent()) {
                return withMods(translations.get(), code);
            }
            LOGGER.warn("Minecraft does not have the language {}. Using {} for missing translations", code, ENGLISH);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn(
                    "Could not download the language {}. Using {}. Run \"discordbridge reload\" to try again",
                    code,
                    ENGLISH,
                    e);
            allowRetry(request);
        }
        return withMods(Map.of(), code);
    }

    private Map<String, String> withMods(Map<String, String> vanillaTranslations, String code) {
        Map<String, String> merged = new HashMap<>(vanillaTranslations);
        if (!modsUnlinkable) {
            merged.putAll(readMods(code));
        }
        return Collections.unmodifiableMap(merged);
    }

    private Map<String, String> readMods(String code) {
        try {
            return mods.load(code);
        } catch (RuntimeException e) {
            LOGGER.warn("Could not read the {} translations of the mods", code, e);
        } catch (LinkageError e) {
            modsUnlinkable = true;
            LOGGER.error(
                    "Could not read the translations of the mods; the loader API may have changed."
                            + " Using only the Minecraft translations",
                    e);
        }
        return Map.of();
    }
}
