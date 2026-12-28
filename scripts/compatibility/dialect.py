"""What differs between the versions of Minecraft: commands, and which texts belong to what the check does."""

from targets import parse

# Forge for these has no event for advancements
WITHOUT_ADVANCEMENTS = {("Forge", "1.12"), ("Forge", "1.12.1")}
PLAIN_KILL, GENERIC_KILL = "death.attack.outOfWorld", "death.attack.genericKill"


class Dialect:
    """The commands and texts of one Minecraft."""

    def __init__(self, runtime, minecraft, translations):
        """Takes the texts in the language that the mod sends."""
        self._version = parse(minecraft)
        self._translations = translations
        self.has_advancements = (runtime, minecraft) not in WITHOUT_ADVANCEMENTS
        self.has_achievements = self._version < (1, 12)

    @property
    def has_teams(self):
        """Does it have the commands /team and /teammsg?"""
        return self._version >= (1, 14)

    @property
    def can_tell_oneself(self):
        return self._version >= (1, 13)

    def advancement(self, player):
        """Return the command that grants an announced advancement, and the title."""
        if self.has_achievements:
            return f"achievement give achievement.mineWood {player}", self._translations["achievement.mineWood"]
        return (f"advancement grant {player} only minecraft:story/mine_stone",
                self._translations["advancements.story.mine_stone.title"])

    @property
    def inventory_title(self):
        """The title of the achievement for opening the inventory."""
        return self._translations["achievement.openInventory"]

    @property
    def kill(self):
        """The command to die. From 1.13 to 1.14.4 it needs a target."""
        return "/kill @s" if self._version >= (1, 13) else "/kill"

    def killed(self, player):
        """Return the message for /kill. It has a text of its own since 1.20."""
        key = GENERIC_KILL if self._version >= (1, 20) else PLAIN_KILL
        return self._translations[key].replace("%1$s", player)
