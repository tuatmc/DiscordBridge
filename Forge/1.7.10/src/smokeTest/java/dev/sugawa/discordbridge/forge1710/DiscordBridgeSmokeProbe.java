package dev.sugawa.discordbridge.forge1710;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import dev.sugawa.discordbridge.discord.incoming.ChatLine;
import dev.sugawa.discordbridge.language.LanguageFiles;
import dev.sugawa.discordbridge.language.LanguageFormat;
import dev.sugawa.discordbridge.language.LanguageService;
import dev.sugawa.discordbridge.language.Translations;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.event.ClickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * 非配布の隔離サーバー用probe. 描画とruntime linkingだけを検査し,
 * 本体イベントやDiscord通信の成功を主張しない. token/configを読まない.
 */
@Mod(
        modid = "discordbridge_smoke_probe",
        name = "DiscordBridge Runtime Smoke Probe (NOT FOR DISTRIBUTION)",
        version = "test-only",
        acceptedMinecraftVersions = "[1.7.10]",
        acceptableRemoteVersions = "*",
        dependencies = "required-after:discordbridge")
public final class DiscordBridgeSmokeProbe {
    private static final Logger LOGGER = LogManager.getLogger("DiscordBridgeSmoke");
    private static final String DEATH = "death.attack.generic";
    private static final String INVENTORY = "container.inventory";
    private static final String ACHIEVEMENT = "achievement.openInventory";
    private static final List<String> KEYS = List.of(DEATH, INVENTORY, ACHIEVEMENT);
    private final AtomicReference<Map<String, String>> japaneseMods = new AtomicReference<>();
    private MinecraftServer server;
    private LanguageService language;
    private HttpClient http;
    private Map<String, String> japaneseCache;
    private long startedAt;

    /** 隔離サーバーのコンソール用コマンドだけを登録する. */
    @Mod.EventHandler
    public void starting(FMLServerStartingEvent event) {
        server = event.getServer();
        event.registerServerCommand(new ProbeCommand());
    }

    /** probe自身のHTTPクライアントを閉じる. Discord用クライアントは作らない. */
    @Mod.EventHandler
    public void stopped(FMLServerStoppedEvent event) {
        if (http != null) {
            http.shutdownNow();
        }
        server = null;
    }

    private final class ProbeCommand extends CommandBase {
        @Override
        public String getCommandName() {
            return "discordbridgeprobe";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "discordbridgeprobe [translation]";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 4;
        }

        @Override
        public boolean canCommandSenderUseCommand(ICommandSender sender) {
            return sender == server;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            if (sender != server) {
                sender.addChatMessage(new ChatComponentText("DBSMOKE DENIED console_only"));
                return;
            }
            if (args.length > 1 || args.length == 1 && !args[0].equals("translation")) {
                report("FAIL usage discordbridgeprobe_translation");
                return;
            }
            try {
                runProbe();
            } catch (IOException | RuntimeException | LinkageError failure) {
                report("FAIL exception " + failure.getClass().getName());
                LOGGER.error("Smoke renderer/linkage failure", SafeFailure.withoutMessages(failure));
            }
        }
    }

    private void runProbe() throws IOException {
        if (language == null) {
            beginLoading();
            return;
        }
        Translations translations = language.current();
        Map<String, String> mods = japaneseMods.get();
        if (mods == null || !translations.selected().keySet().containsAll(KEYS)) {
            boolean timedOut = System.nanoTime() - startedAt > 30_000_000_000L;
            report((timedOut ? "FAIL" : "NOT_READY") + " language_loading retry_command");
            return;
        }
        for (String key : KEYS) {
            String expected = mods.getOrDefault(key, japaneseCache.get(key));
            require(expected.equals(translations.selected().get(key)), "selected_language_" + key);
            require(hasJapanese(expected), "japanese_value_" + key);
            require(!expected.equals(translations.english().get(key)), "not_english_fallback_" + key);
        }
        report("PASS language_ready selected_keys=" + translations.selected().size() + " mod_keys=" + mods.size());
        checkRendering(translations);
        checkAttachments();
        report("PASS COMPLETE renderer_runtime_linking_only no_discord_no_real_player_events");
    }

    private void beginLoading() throws IOException {
        LegacyServerAccess access = new LegacyServerAccess(server, new ServerTasks());
        Path directory = access.serverDirectory();
        Path cache = directory.resolve("discordbridge/lang/1.7.10/ja_jp.lang");
        // Wait for the main smoke run's cache. Avoid racing a second download into its temporary file.
        if (!Files.isRegularFile(cache) || Files.size(cache) == 0) {
            report("NOT_READY ja_jp_cache_missing run_main_language_command_then_retry");
            return;
        }
        try (InputStream input = Files.newInputStream(cache)) {
            japaneseCache = LanguageFiles.parse(input, LanguageFormat.LEGACY_LANG);
        }
        require(japaneseCache.keySet().containsAll(KEYS), "ja_cache_keys");
        try (InputStream input = access.openEnglish()) {
            Map<String, String> english = LanguageFiles.parse(input, LanguageFormat.LEGACY_LANG);
            require(english.keySet().containsAll(KEYS), "english_resource_keys");
            require("Taking Inventory".equals(english.get(ACHIEVEMENT)), "english_inventory_title");
        }
        report("PASS english_resource_and_ja_cache");
        LegacyModTranslations mods = new LegacyModTranslations(directory);
        http = HttpClient.newHttpClient();
        language = new LanguageService(http, code -> {
            Map<String, String> loaded = mods.load(code);
            if (code.equals("ja_jp")) {
                japaneseMods.set(Map.copyOf(loaded));
            }
            return loaded;
        });
        startedAt = System.nanoTime();
        language.start(access, "ja_jp");
        report("NOT_READY language_loading retry_command");
    }

    private void checkRendering(Translations translations) {
        assertText(
                "formatting_codes",
                "色付き text §g",
                LegacyComponentText.render(new ChatComponentText("§A色付き §ltext§r §g"), translations));
        String inventory = translations.selected().get(INVENTORY);
        assertText(
                "inventory",
                inventory,
                LegacyComponentText.render(new ChatComponentTranslation(INVENTORY), translations));
        assertText(
                "taking_inventory",
                translations.selected().get(ACHIEVEMENT),
                LegacyComponentText.render(AchievementList.openInventory.func_150951_e(), translations));
        String template = translations.selected().get(DEATH);
        assertText(
                "death",
                String.format(Locale.ROOT, template, "SmokePlayer"),
                LegacyComponentText.render(new ChatComponentTranslation(DEATH, "SmokePlayer"), translations));
        IChatComponent nested =
                new ChatComponentText("SmokePlayer/").appendSibling(new ChatComponentTranslation(INVENTORY));
        assertText(
                "death_nested",
                String.format(Locale.ROOT, template, "SmokePlayer/" + inventory),
                LegacyComponentText.render(new ChatComponentTranslation(DEATH, nested), translations));
    }

    private static void checkAttachments() {
        IChatComponent message = LegacyServerAccess.toComponent(new ChatLine(
                "<Smoke> test  ",
                List.of(new ChatLine.Attachment("画像.png", URI.create("https://example.test/probe.png")))));
        assertText("attachment_text", "<Smoke> test [画像.png]", message.getUnformattedText());
        require(message.getChatStyle().getChatClickEvent() == null, "message_not_clickable");
        require(message.getSiblings().size() == 2, "attachment_sibling_count");
        IChatComponent link = (IChatComponent) message.getSiblings().get(1);
        ClickEvent click = link.getChatStyle().getChatClickEvent();
        require(click != null && click.getAction() == ClickEvent.Action.OPEN_URL, "attachment_open_url");
        require("https://example.test/probe.png".equals(click.getValue()), "attachment_url");
        report("PASS attachment_click_scope");
    }

    private static void assertText(String label, String expected, String actual) {
        String plainExpected = expected.replaceAll("(?i)§[0-9A-FK-OR]", "");
        require(plainExpected.equals(actual), label);
        report("PASS " + label + " actual=" + ascii(actual));
    }

    private static boolean hasJapanese(String text) {
        return text.codePoints().anyMatch(code -> code >= 0x3040 && code <= 0x30ff || code >= 0x3400 && code <= 0x9fff);
    }

    private static String ascii(String text) {
        StringBuilder result = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (character >= 0x20 && character <= 0x7e && character != '\\') {
                result.append(character);
            } else {
                result.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
            }
        }
        return result.toString();
    }

    private static void require(boolean condition, String check) {
        if (!condition) {
            report("FAIL " + check);
            throw new IllegalStateException("Smoke assertion failed");
        }
    }

    private static void report(String result) {
        LOGGER.info("DBSMOKE " + result);
    }
}
