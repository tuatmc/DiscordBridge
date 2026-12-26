package dev.sugawa.discordbridge.forge1710;

import dev.sugawa.discordbridge.language.Translations;
import dev.sugawa.discordbridge.text.TranslationFormat;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

/** 1.7.10のコンポーネントを, サーバーの既定言語に依存せず翻訳する. */
public final class LegacyComponentText {
    // The equivalent Minecraft helper is client-only in 1.7.10.
    private static final Pattern FORMATTING_CODES = Pattern.compile("(?i)§[0-9A-FK-OR]");

    private LegacyComponentText() {}

    /** 翻訳して装飾の無い文字列にする. */
    public static String render(IChatComponent component, Translations translations) {
        StringBuilder text = new StringBuilder();
        append(text, component, translations);
        return FORMATTING_CODES.matcher(text).replaceAll("");
    }

    private static void append(StringBuilder text, IChatComponent component, Translations translations) {
        if (component instanceof ChatComponentTranslation translated) {
            String template = translations.find(translated.getKey()).orElse(translated.getKey());
            List<String> args = Arrays.stream(translated.getFormatArgs())
                    .map(arg -> arg instanceof IChatComponent child ? render(child, translations) : String.valueOf(arg))
                    .toList();
            text.append(TranslationFormat.format(template, args));
        } else {
            text.append(component.getUnformattedTextForChat());
        }
        for (Object sibling : component.getSiblings()) {
            append(text, (IChatComponent) sibling, translations);
        }
    }
}
