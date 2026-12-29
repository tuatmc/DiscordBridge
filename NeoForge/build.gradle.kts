import net.neoforged.moddevgradle.dsl.NeoForgeExtension
import org.gradle.util.GradleVersion

subprojects {
    pluginManager.withPlugin("net.neoforged.moddev") {
        apply(from = rootProject.file("gradle/mod.gradle.kts"))
        addNeoForge()
        registerMod()
        if (property("core") == "java8") distributeShadedJar()
        if (hidesLibraries()) showLibrariesInDevelopment()
        registerRuns()
        fillModsToml()
    }
}

fun Project.addNeoForge() {
    val loader = extra["loader"] as String
    the<NeoForgeExtension>().enable {
        version = loader
        // Decompilation uses a lot of memory and can crash
        isDisableRecompilation = true
    }
}

fun Project.registerMod() {
    val main = the<SourceSetContainer>()["main"]
    the<NeoForgeExtension>().mods.register("discordnotify") { sourceSet(main) }
}

/** In development, NeoForge before 1.21.9 hides the jars on the classpath that are not mods. */
fun Project.hidesLibraries() = GradleVersion.version(extra["minecraft"] as String) < GradleVersion.version("1.21.9")

fun Project.showLibrariesInDevelopment() {
    val libraries = if (property("core") == "java8") files(tasks.named("librariesForRuns")) else project(":core:java21")
    dependencies { "additionalRuntimeClasspath"(libraries) }
}

/** The shaded jar already has the final names, because NeoForge runs with those of Mojang. */
fun Project.distributeShadedJar() {
    tasks.named("assemble") { dependsOn("shadowJar") }
}

fun Project.registerRuns() {
    the<NeoForgeExtension>().runs {
        register("server") {
            server()
            programArgument("--nogui")
        }
    }
    // Allows commands to be entered in the server console
    tasks.withType<JavaExec>().configureEach { standardInput = System.`in` }
}

fun Project.fillModsToml() {
    val properties =
        mapOf(
            "version" to version,
            "minecraft" to property("minecraftRange"),
            "neoforge" to property("loaderRange"),
        )
    tasks.named<ProcessResources>("processResources") {
        inputs.properties(properties)
        filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) { expand(properties) }
    }
}
