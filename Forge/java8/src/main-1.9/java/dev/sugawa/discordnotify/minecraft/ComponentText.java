package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.text.JsonText;
import java.util.regex.Pattern;
import net.minecraft.util.text.ITextComponent;

/** Turns chat components into plain text. */
final class ComponentText {
    /** The colors of teams are such codes around the name of a player. */
    private static final Pattern FORMATTING_CODE = Pattern.compile("(?i)\\u00a7[0-9a-fk-or]");

    private ComponentText() {}

    /** Translates the component. */
    static String render(ITextComponent component, Translations translations) {
        String text = JsonText.render(ITextComponent.Serializer.componentToJson(component), translations);
        return FORMATTING_CODE.matcher(text).replaceAll("");
    }
}
