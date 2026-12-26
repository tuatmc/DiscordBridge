package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.sugawa.discordbridge.language.Translations;
import java.util.Map;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import org.junit.jupiter.api.Test;

class LegacyComponentTextTest {
    @Test
    void stripsOnlyLegacyFormattingCodesWithoutClientOnlyMinecraftHelper() {
        IChatComponent text = new ChatComponentText("§0zero §9nine §acolor §FWHITE §Khidden §rreset §gunknown §");
        assertEquals(
                "zero nine color WHITE hidden reset §gunknown §",
                LegacyComponentText.render(text, new Translations(Map.of(), Map.of())));
    }

    @Test
    void translatesNestedDeathMessageAndSiblingsWithoutGlobalLocale() {
        IChatComponent victim = new ChatComponentText("§aAlex").appendText("!");
        IChatComponent weapon = new ChatComponentTranslation("item.weapon.name");
        IChatComponent death = new ChatComponentTranslation("death.attack.player.item", victim, "Steve", weapon)
                .appendSibling(new ChatComponentText(" [test]"));
        Translations translations = new Translations(
                Map.of("death.attack.player.item", "%1$sは%2$sの%3$sに倒された"), Map.of("item.weapon.name", "Sword"));
        assertEquals("Alex!はSteveのSwordに倒された [test]", LegacyComponentText.render(death, translations));
    }

    @Test
    void keepsUnknownKeysAndIncompleteTemplates() {
        Translations translations = new Translations(Map.of("broken", "%2$s"), Map.of());
        assertEquals(
                "unknown.key", LegacyComponentText.render(new ChatComponentTranslation("unknown.key"), translations));
        assertEquals("%2$s", LegacyComponentText.render(new ChatComponentTranslation("broken", "one"), translations));
    }
}
