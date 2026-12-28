package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.text.TranslationFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Turns components into text. Does not use the language of Minecraft. */
public final class ComponentText {
    private ComponentText() {}

    /** Translates the component into text without formatting. */
    public static String render(Component component, Translations translations) {
        StringBuilder text = new StringBuilder();
        append(text, component, translations);
        return text.toString();
    }

    private static void append(StringBuilder text, Component component, Translations translations) {
        text.append(renderContents(component, translations));
        for (Component sibling : component.getSiblings()) {
            append(text, sibling, translations);
        }
    }

    private static String renderContents(Component component, Translations translations) {
        return switch (component.getContents()) {
            case TranslatableContents translatable -> translate(translatable, translations);
            case KeybindContents keybind -> translations.find(keybind.getName()).orElse(keybind.getName());
            default -> component.plainCopy().getString();
        };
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
