import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    alias(libs.plugins.fabric.loom) apply false
    alias(libs.plugins.fabric.loom.remap) apply false
}

val nightConfig = listOf(libs.night.config.core, libs.night.config.toml)
val nightConfigLicenses = file("licenses")

subprojects {
    val isObfuscated = name == "1.21.1"
    apply(plugin = if (isObfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")
    apply(from = rootProject.file("gradle/mod.gradle.kts"))

    val main = the<SourceSetContainer>().named("main")
    val loom = the<LoomGradleExtensionAPI>()
    loom.mods.register("discordbridge") { sourceSet(main.get()) }

    @Suppress("UNCHECKED_CAST")
    val pinnedVersions = extra["pinnedVersions"] as Map<String, String>

    dependencies {
        val modImplementation = if (isObfuscated) "modImplementation" else "implementation"
        "minecraft"("com.mojang:minecraft:${pinnedVersions["minecraft"]}")
        if (isObfuscated) "mappings"(loom.officialMojangMappings())
        modImplementation("net.fabricmc:fabric-loader:${pinnedVersions["fabric-loader"]}")
        modImplementation("net.fabricmc.fabric-api:fabric-api:${pinnedVersions["fabric-api"]}")
        nightConfig.forEach {
            "implementation"(it)
            "include"(it)
        }
    }

    tasks.named<Jar>("jar") {
        from(nightConfigLicenses) { into("licenses") }
    }
}
