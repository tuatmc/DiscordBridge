package dev.sugawa.discordnotify.language;

import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Provides the translations for the notifications. */
public final class LanguageService {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final URI VERSION_MANIFEST =
            URI.create("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
    private static final URI ASSET_OBJECTS = URI.create("https://resources.download.minecraft.net/");
    private static final String ENGLISH = "en_us";
    private static final Pattern LANGUAGE_CODE = Pattern.compile("[a-z0-9_]+");

    private final AssetDownloader downloader;
    private final ModTranslations mods;
    private VanillaLanguages vanilla;
    private Map<String, String> vanillaEnglish = Collections.emptyMap();
    private long latestRequest;
    private Optional<String> activeCode = Optional.empty();
    private volatile Translations current = new Translations(Collections.emptyMap(), Collections.emptyMap());
    /** The loader API could not be linked. That stays so, and mods are not read again. */
    private volatile boolean modsUnlinkable;

    /** Downloads from Mojang. */
    public LanguageService(Transport transport, ModTranslations mods) {
        this(transport, mods, VERSION_MANIFEST, ASSET_OBJECTS);
    }

    /** Takes the version manifest and the place of the assets, which ends with a slash. */
    LanguageService(Transport transport, ModTranslations mods, URI versionManifest, URI assetObjects) {
        this.downloader = new AssetDownloader(transport, versionManifest, assetObjects);
        this.mods = mods;
    }

    /** Reads vanilla English, and starts to load the rest on the language thread. */
    public void start(MinecraftAccess minecraft, String language) {
        String version = minecraft.version();
        Path cache = minecraft.serverDirectory().resolve("discordnotify/lang").resolve(version);
        LanguageFormat format = minecraft.languageFormat();
        vanilla = new VanillaLanguages(downloader, new LanguageCache(cache, format), format, version);
        vanillaEnglish = readEnglish(minecraft);
        current = new Translations(Collections.emptyMap(), vanillaEnglish);
        change(language);
    }

    /** Changes the language, after start. English until it is loaded. The same language is loaded again only after a failure. */
    public void change(String language) {
        Optional<String> code = toCode(language);
        if (!code.isPresent()) {
            LOGGER.warn("Invalid language \"{}\". Using {}", language, ENGLISH);
        }
        startLoading(code.orElse(ENGLISH));
    }

    /** The current translations. Does not wait. */
    public Translations current() {
        return current;
    }

    private static Optional<String> toCode(String language) {
        String code = language.toLowerCase(Locale.ROOT).replace('-', '_');
        return Optional.of(code)
                .filter(candidate -> LANGUAGE_CODE.matcher(candidate).matches());
    }

    private static Map<String, String> readEnglish(MinecraftAccess minecraft) {
        try (InputStream file = minecraft.openEnglish()) {
            return minecraft.languageFormat().parse(file);
        } catch (IOException e) {
            LOGGER.error("Could not read {} from the Minecraft server", ENGLISH, e);
            return Collections.emptyMap();
        }
    }

    private synchronized void startLoading(String code) {
        if (activeCode.equals(Optional.of(code))) {
            return;
        }
        activeCode = Optional.of(code);
        long request = ++latestRequest;
        current = new Translations(Collections.emptyMap(), current.english());
        Thread thread = new Thread(() -> load(request, code), "DiscordNotify-Language");
        thread.setDaemon(true);
        thread.start();
    }

    private void load(long request, String code) {
        Map<String, String> english = withMods(vanillaEnglish, ENGLISH);
        boolean latest = publish(request, new Translations(Collections.emptyMap(), english));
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
            LOGGER.warn("Minecraft does not have the language {}. Using {}", code, ENGLISH);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn(
                    "Could not download the language {}. Using {}. Run \"discordnotify reload\" to try again",
                    code,
                    ENGLISH,
                    e);
            allowRetry(request);
        }
        return Collections.emptyMap();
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
        return Collections.emptyMap();
    }
}
