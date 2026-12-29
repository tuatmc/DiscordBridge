import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.apache.tools.ant.filters.ReplaceTokens
import org.gradle.util.GradleVersion

plugins {
    base
    checkstyle
    alias(libs.plugins.fabric.loom) apply false
    alias(libs.plugins.fabric.loom.remap) apply false
    alias(libs.plugins.forge.gradle) apply false
    alias(libs.plugins.forge.renamer) apply false
    alias(libs.plugins.neoforge.moddev) apply false
    alias(libs.plugins.shadow) apply false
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

// The scripts in gradle/ cannot see the classes of plugins, so this is here. gradle/mod.gradle.kts applies the plugin
subprojects { pluginManager.withPlugin("com.gradleup.shadow") { shade() } }

/**
 * Puts core/java8 and Night Config into the jar. Night Config moves to a package of this mod, because its version in
 * the loader changes inside the ranges, and Forge before 1.13 has none.
 */
fun Project.shade() {
    // Forge before 1.17 cannot read classes for newer Java versions
    val newestJava = if (GradleVersion.version(name) < GradleVersion.version("1.17")) 8 else 17
    val versionFolder = Regex("META-INF/versions/(\\d+)(/.*)?")
    val embed =
        configurations.create("embed") {
            isCanBeConsumed = false
            isTransitive = false
        }
    dependencies {
        listOf(libs.night.config.core, libs.night.config.toml, project(":core:java8")).forEach {
            "compileOnly"(it)
            embed(it)
        }
    }
    tasks.named<Jar>("jar") { enabled = false }
    tasks.named<ShadowJar>("shadowJar") {
        embedLibraries(embed)
        archiveClassifier = ""
        addMultiReleaseAttribute = newestJava > 8
        exclude { file -> versionFolder.matchEntire(file.path)?.let { it.groupValues[1].toInt() > newestJava } ?: false }
        includeLicenses()
    }
    prepareLibrariesForRuns(embed)
}

/**
 * Development runs use the same packages as the jar, because Forge has another version of Night Config. No classes for
 * newer Java versions, because loaders for Minecraft before 1.20.5 cannot start with the manifests of Night Config.
 */
fun Project.prepareLibrariesForRuns(embed: Configuration) {
    val libraries =
        tasks.register<ShadowJar>("librariesForRuns") {
            embedLibraries(embed)
            archiveFileName = "libraries.jar"
            destinationDirectory = layout.buildDirectory.dir("tmp/librariesForRuns")
            addMultiReleaseAttribute = false
            exclude("META-INF/versions/**")
        }
    dependencies { "runtimeOnly"(files(libraries)) }
}

fun ShadowJar.embedLibraries(embed: Configuration) {
    configurations = listOf(embed)
    exclude("META-INF/maven/**", "**/module-info.class")
    relocate("com.electronwill.nightconfig", "dev.sugawa.discordnotify.library.nightconfig")
}

/** Night Config has a notice of its own here, because the other one is about an unchanged library in its own jar. */
fun ShadowJar.includeLicenses() {
    val tokens = mapOf("NIGHT_CONFIG_VERSION" to libs.versions.night.config.get())
    inputs.property("noticeTokens", tokens)
    from(rootProject.file("LICENSE"))
    from(rootProject.file("licenses/night-config")) {
        exclude("NOTICE.txt")
        into("licenses/night-config")
    }
    from(rootProject.file("licenses/night-config-relocated")) {
        into("licenses/night-config")
        filter<ReplaceTokens>("tokens" to tokens)
    }
}
