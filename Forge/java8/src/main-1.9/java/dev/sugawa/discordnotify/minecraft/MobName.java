package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.language.Translations;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

/** The name of a mob, which the game writes in the language of the server, between the prefix and suffix of its team. */
final class MobName {
    private final Entity mob;
    private final Translations translations;

    /** Takes the mob and the known translations. */
    MobName(Entity mob, Translations translations) {
        this.mob = mob;
        this.translations = translations;
    }

    /** The name as the game writes it. */
    String written() {
        return mob.getDisplayName().getUnformattedText();
    }

    /** The same name with a translation key. Empty for a name that a player gave, or that has no known translation. */
    Optional<ITextComponent> translatable() {
        String key = "entity." + EntityList.getEntityString(mob) + ".name";
        return mob.hasCustomName() || !translations.find(key).isPresent() ? Optional.empty() : replaceName(key);
    }

    private Optional<ITextComponent> replaceName(String key) {
        String name = new TextComponentTranslation(key).getUnformattedText();
        String written = written();
        int start = written.indexOf(name);
        return start < 0
                ? Optional.empty()
                : Optional.of(new TextComponentString(written.substring(0, start))
                        .appendSibling(new TextComponentTranslation(key))
                        .appendText(written.substring(start + name.length())));
    }
}
