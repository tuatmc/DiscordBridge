plugins {
    base
    checkstyle
    alias(libs.plugins.fabric.loom) apply false
    alias(libs.plugins.fabric.loom.remap) apply false
    alias(libs.plugins.forge.gradle) apply false
    alias(libs.plugins.neoforge.moddev) apply false
    alias(libs.plugins.spotless)
}

// Files, not source sets, so that shared sources are checked once and no module has to prepare Minecraft
val javaSources =
    files(
        listOf("core", "Fabric", "Forge", "NeoForge").map {
            fileTree(it) { include("src/**/*.java", "*/src/**/*.java", "*/declaration/**/*.java") }
        },
    )

repositories.mavenCentral()

spotless {
    java {
        target(javaSources)
        palantirJavaFormat(libs.versions.palantir.java.format.get())
        removeUnusedImports()
    }
}

checkstyle {
    toolVersion = libs.versions.checkstyle.get()
    maxWarnings = 0
}

val lint = tasks.register<Checkstyle>("lint") {
    source(javaSources)
    classpath = files()
}
tasks.check { dependsOn(lint) }

// Maven Central answers 429 when asked too much, so it is not asked for what it lacks. It has some net.fabricmc and
// net.neoforged libraries, which also come from the repositories of their projects, to leave out the whole groups
subprojects {
    repositories {
        mavenCentral {
            content {
                excludeGroupByRegex("(remapped\\.)?net\\.(fabricmc|minecraft|minecraftforge|neoforged)(\\..*)?")
                excludeGroupByRegex("loom|com\\.mojang|cpw\\.mods|de\\.oceanlabs\\.mcp")
                excludeGroupByRegex("com\\.paulscode|tv\\.twitch|lzma|oshi-project")
                excludeModule("com.ibm.icu", "icu4j-core-mojang")
                excludeVersion("java3d", "vecmath", "1.5.2")
                excludeVersionByRegex("net\\.jodah", "typetools", "0\\.8\\..*")
                excludeModule("org.spongepowered", "mixin")
                excludeVersionByRegex("org\\.lwjgl|com\\.google\\.jimfs", ".*", ".*-(mojang|fabric).*")
            }
        }
    }
}
