package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.text.FormattingCodes;
import dev.sugawa.discordnotify.text.JsonText;
import net.minecraft.util.text.ITextComponent;

/** Turns chat components into plain text. */
final class ComponentText {
    private ComponentText() {}

    /** Translates the component. The colors of teams are codes around the name of a player. */
    static String render(ITextComponent component, Translations translations) {
        String text = JsonText.render(ITextComponent.Serializer.componentToJson(component), translations);
        return FormattingCodes.remove(text);
    }
}
