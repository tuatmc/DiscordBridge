package dev.sugawa.discordbridge.minecraft;

import dev.sugawa.discordbridge.language.Translations;
import dev.sugawa.discordbridge.text.TranslationFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Componentの文字列への変換. Minecraftの言語は使わない. */
public final class ComponentText {
    private ComponentText() {}

    /** 翻訳して, 装飾の無い文字列にする. */
    public static String render(Component component, Translations translations) {
        StringBuilder text = new StringBuilder();
        append(text, component, translations);
        return text.toString();
    }

    private static void append(StringBuilder text, Component component, Translations translations) {
        appendContents(text, component.getContents(), translations);
        for (Component sibling : component.getSiblings()) {
            append(text, sibling, translations);
        }
    }

    private static void appendContents(StringBuilder text, ComponentContents contents, Translations translations) {
        if (contents instanceof TranslatableContents translatable) {
            text.append(translate(translatable, translations));
        } else if (contents instanceof KeybindContents keybind) {
            text.append(translations.find(keybind.getName()).orElse(keybind.getName()));
        } else {
            contents.visit(part -> {
                text.append(part);
                return Optional.empty();
            });
        }
    }

    private static String translate(TranslatableContents contents, Translations translations) {
        String template = translations
                .find(contents.getKey())
                .or(() -> Optional.ofNullable(contents.getFallback()))
                .orElse(contents.getKey());
        List<String> args = Arrays.stream(contents.getArgs())
                .map(arg -> arg instanceof Component component ? render(component, translations) : String.valueOf(arg))
                .toList();
        return TranslationFormat.format(template, args);
    }
}
