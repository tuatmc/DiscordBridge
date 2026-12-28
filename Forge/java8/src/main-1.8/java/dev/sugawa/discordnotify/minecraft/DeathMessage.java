package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.language.Translations;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.CombatEntry;
import net.minecraft.util.CombatTracker;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;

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
    IChatComponent translatable() {
        IChatComponent message = combat.getDeathMessage();
        return message instanceof ChatComponentTranslation
                ? withKeys((ChatComponentTranslation) message.createCopy())
                : message;
    }

    /** Changes only the names, so that text that other mods appended stays. The first part is the player who died. */
    private IChatComponent withKeys(ChatComponentTranslation message) {
        Map<String, String> keys = keysOfNames();
        Object[] parts = message.getFormatArgs();
        for (int i = 1; i < parts.length; i++) {
            String key = parts[i] instanceof IChatComponent
                    ? keys.get(((IChatComponent) parts[i]).getUnformattedText())
                    : null;
            if (key != null) {
                parts[i] = new ChatComponentTranslation(key);
            }
        }
        return message;
    }

    /** The translation keys of all who hurt the player, by the names in the language of the server. */
    private Map<String, String> keysOfNames() {
        Map<String, String> keys = new HashMap<>();
        for (Object entry : combat.combatEntries) {
            attackersIn((CombatEntry) entry).forEach(attacker -> {
                String key = "entity." + EntityList.getEntityString(attacker) + ".name";
                if (translations.find(key).isPresent()) {
                    keys.put(StatCollector.translateToLocal(key), key);
                }
            });
        }
        return keys;
    }

    /** The mob, and the arrow or the like that it used. */
    private static Stream<Entity> attackersIn(CombatEntry entry) {
        return Stream.of(entry.getDamageSrc().getEntity(), entry.getDamageSrc().getSourceOfDamage())
                .filter(attacker -> attacker != null && !(attacker instanceof EntityPlayer));
    }
}
