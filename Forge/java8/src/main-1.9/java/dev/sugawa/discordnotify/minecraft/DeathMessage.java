package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.language.Translations;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.CombatEntry;
import net.minecraft.util.CombatTracker;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

/** The death message of a player. The game writes the names of mobs into it in the language of the server. */
final class DeathMessage {
    private final CombatTracker combat;
    private final Translations translations;

    /** Takes what happened to the player, and the known translations. */
    DeathMessage(CombatTracker combat, Translations translations) {
        this.combat = combat;
        this.translations = translations;
    }

    /** The message with names of mobs that can be translated. Names that players gave to mobs stay. */
    ITextComponent translatable() {
        ITextComponent message = combat.getDeathMessage();
        return message instanceof TextComponentTranslation
                ? withKeys((TextComponentTranslation) message.createCopy())
                : message;
    }

    /** Changes only the names, so that text that other mods appended stays. The first part is the player who died. */
    private ITextComponent withKeys(TextComponentTranslation message) {
        Map<String, ITextComponent> names = translatableNames();
        Object[] parts = message.getFormatArgs();
        for (int i = 1; i < parts.length; i++) {
            if (parts[i] instanceof ITextComponent) {
                ITextComponent part = (ITextComponent) parts[i];
                parts[i] = names.getOrDefault(part.getUnformattedText(), part);
            }
        }
        return message;
    }

    /** The names of all mobs who hurt the player, by how the game writes them. */
    private Map<String, ITextComponent> translatableNames() {
        Map<String, ITextComponent> names = new HashMap<>();
        for (CombatEntry entry : combat.combatEntries) {
            attackersIn(entry)
                    .map(attacker -> new MobName(attacker, translations))
                    .forEach(name -> name.translatable().ifPresent(text -> names.put(name.written(), text)));
        }
        return names;
    }

    /** The mob, and the arrow or the like that it used. */
    private static Stream<Entity> attackersIn(CombatEntry entry) {
        return Stream.of(
                        entry.getDamageSrc().getTrueSource(),
                        entry.getDamageSrc().getImmediateSource())
                .filter(attacker -> attacker != null && !(attacker instanceof EntityPlayer));
    }
}
