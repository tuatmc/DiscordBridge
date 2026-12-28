package dev.sugawa.discordnotify.forge;

/** Values of gradle.properties for the @Mod annotation. */
final class Declaration {
    /** The version of the mod. */
    static final String VERSION = "${version}";

    /** Supported Minecraft versions, as a Maven range. */
    static final String MINECRAFT_RANGE = "${minecraft}";

    /** Supported Forge versions, as a Maven range. */
    static final String FORGE_RANGE = "${forge}";

    private Declaration() {}
}
