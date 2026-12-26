import java.lang.module.ModuleDescriptor.Version
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import org.apache.tools.ant.filters.ReplaceTokens

plugins {
    alias(libs.plugins.fabric.loom) apply false
    alias(libs.plugins.fabric.loom.remap) apply false
}

val nightConfig = listOf(libs.night.config.core, libs.night.config.toml)
val nightConfigVersion = libs.versions.night.config.get()
val nightConfigLicenses = file("licenses")

val junitBom = libs.junit.bom
val junitJupiter = libs.junit.jupiter
val junitLauncher = libs.junit.launcher
val sharedTests = file("src/test/java")
val newestMinecraft = childProjects.keys.maxBy { Version.parse(it) }

/** 共有のテストをこのモジュールで動かす. */
fun Project.runSharedTests() {
    check(sharedTests.isDirectory) { "Shared tests not found: $sharedTests" }
    the<SourceSetContainer>().named("test") { java.srcDir(sharedTests) }
    dependencies {
        "testImplementation"(platform(junitBom))
        "testImplementation"(junitJupiter)
        "testRuntimeOnly"(junitLauncher)
    }
    tasks.named<Test>("test") { useJUnitPlatform() }
}

subprojects {
    val isObfuscated = findProperty("obfuscated") == "true"
    apply(plugin = if (isObfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")
    apply(from = rootProject.file("gradle/mod.gradle.kts"))

    val main = the<SourceSetContainer>().named("main")
    val loom = the<LoomGradleExtensionAPI>()
    loom.mods.register("discordbridge") { sourceSet(main.get()) }

    val configFile = configurations.create("configFile") {
        isCanBeConsumed = false
        isTransitive = false
    }

    dependencies {
        configFile(project(":config-file"))
        "compileOnly"(project(":config-file"))
        val modImplementation = if (isObfuscated) "modImplementation" else "implementation"
        "minecraft"("com.mojang:minecraft:$name")
        if (isObfuscated) "mappings"(loom.officialMojangMappings())
        modImplementation("net.fabricmc:fabric-loader:${property("fabric-loader")}")
        modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric-api")}")
        nightConfig.forEach {
            "implementation"(it)
            "include"(it)
        }
    }

    tasks.named<ProcessResources>("processResources") {
        from(zipTree(configFile.elements.map { it.single() })) {
            exclude("META-INF/MANIFEST.MF")
        }
    }

    tasks.named<Jar>("jar") {
        val noticeTokens = mapOf("NIGHT_CONFIG_VERSION" to nightConfigVersion)
        inputs.property("noticeTokens", noticeTokens)
        from(nightConfigLicenses) {
            into("licenses")
            filesMatching("**/NOTICE.txt") { filter<ReplaceTokens>("tokens" to noticeTokens) }
        }
    }

    if (name == newestMinecraft) runSharedTests()
}
