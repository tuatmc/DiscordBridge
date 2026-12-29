package dev.sugawa.discordnotify.forge;

/** What the jar needs, for the @Mod annotation. */
final class Requirements {
    /** The mod of Forge is called Forge up to Minecraft 1.10.2, and forge from 1.11 on. */
    static final String FORGE = "after:Forge@" + Declaration.FORGE_RANGE + ";after:forge@" + Declaration.FORGE_RANGE;

    private Requirements() {}
}
