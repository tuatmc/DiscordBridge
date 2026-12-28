package dev.sugawa.discordnotify.forge;

/** What the jar needs, for the @Mod annotation. */
final class Requirements {
    /** The supported versions of Forge. */
    static final String FORGE = "required-after:forge@" + Declaration.FORGE_RANGE;

    private Requirements() {}
}
