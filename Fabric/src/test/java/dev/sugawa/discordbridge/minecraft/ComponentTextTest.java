package dev.sugawa.discordbridge.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.sugawa.discordbridge.language.LanguageFiles;
import dev.sugawa.discordbridge.language.Translations;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.Test;

class ComponentTextTest {
    private static final Component PLAYER =
            Component.literal("[").append("Steve").append("]");
    private static final Component ZOMBIE = Component.translatable("entity.minecraft.zombie");
    private static final Component SWORD =
            ComponentUtils.wrapInSquareBrackets(Component.translatable("item.minecraft.diamond_sword"));

    @Test
    void matchesVanillaInEnglish() throws IOException {
        Map<String, String> english = readEnglish();
        List<String> keys = english.keySet().stream()
                .filter(key -> key.startsWith("death.") || key.startsWith("advancements."))
                .filter(Language.getInstance()::has)
                .toList();
        assertFalse(keys.isEmpty());
        for (String key : keys) {
            Component message = Component.translatable(key, PLAYER, ZOMBIE, SWORD);
            assertEquals(message.getString(), ComponentText.render(message, new Translations(Map.of(), english)), key);
        }
    }

    @Test
    void translatesNestedArguments() {
        Translations japanese = new Translations(
                Map.of(
                        "death.attack.mob.item", "%1$sは%3$sを持った%2$sに殺害された",
                        "entity.minecraft.zombie", "ゾンビ",
                        "item.minecraft.diamond_sword", "ダイヤモンドの剣"),
                Map.of("chat.square_brackets", "[%s]"));
        Component message = Component.translatable("death.attack.mob.item", PLAYER, ZOMBIE, SWORD);
        assertEquals("[Steve]は[ダイヤモンドの剣]を持ったゾンビに殺害された", ComponentText.render(message, japanese));
    }

    @Test
    void usesFallbackOnlyForUnknownKeys() {
        Translations translations = new Translations(Map.of(), Map.of("known", "known %s"));
        Component message = Component.translatableWithFallback("known", "fallback %s", 1)
                .append(Component.translatableWithFallback("unknown", ", fallback %s", true))
                .append(Component.translatable(", unknown.key"))
                .append(Component.keybind(", key.jump"));
        assertEquals("known 1, fallback true, unknown.key, key.jump", ComponentText.render(message, translations));
    }

    private static Map<String, String> readEnglish() throws IOException {
        try (InputStream json = MinecraftServer.class.getResourceAsStream("/assets/minecraft/lang/en_us.json")) {
            return LanguageFiles.parse(json);
        }
    }
}
