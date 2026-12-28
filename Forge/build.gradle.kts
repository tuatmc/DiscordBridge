import net.minecraftforge.gradle.ForgeGradleExtension
import net.minecraftforge.gradle.MinecraftExtensionForProject
import net.minecraftforge.gradle.shadow.net.minecraftforge.gradleutils.shared.ToolsExtension

subprojects {
    pluginManager.withPlugin("net.minecraftforge.gradle") {
        apply(from = rootProject.file("gradle/mod.gradle.kts"))
        addRepositories()
        addForge()
        launchOnGameJava()
        registerRuns()
        fillMetadata()
    }
}

fun Project.addRepositories() {
    val minecraft = the<MinecraftExtensionForProject>()
    val forgeGradle = the<ForgeGradleExtension>()
    repositories {
        minecraft.mavenizer(this)
        maven(forgeGradle.forgeMaven)
        maven(forgeGradle.minecraftLibsMaven)
    }
}

fun Project.addForge() {
    val minecraft = the<MinecraftExtensionForProject>()
    minecraft.accessTransformers.from(accessTransformers())
    val forge = minecraft.dependency("net.minecraftforge:forge:${extra["minecraft"]}-${extra["loader"]}")
    dependencies { "implementation"(forge) }
}

/** Access transformer of the module, if it needs one. */
fun Project.accessTransformers() =
    the<SourceSetContainer>()["main"].resources.matching { include("META-INF/accesstransformer.cfg") }

/**
 * Passes the same Java as Minecraft, because ForgeGradle looks for Java 8 for its launch tool. Without this, the launch
 * tasks cannot be created where Java 8 is missing.
 */
fun Project.launchOnGameJava() {
    val gameJava = extra["gameJava"] as JavaLanguageVersion
    val launcher = the<JavaToolchainService>().launcherFor { languageVersion = gameJava }
    the<ToolsExtension>().configure("slimelauncher") { javaLauncher = launcher }
}

fun Project.registerRuns() {
    the<MinecraftExtensionForProject>().runs { register("server") { args("--nogui") } }
    // Allows commands to be entered in the server console
    tasks.withType<JavaExec>().configureEach { standardInput = System.`in` }
}

fun Project.fillMetadata() {
    val loaderRange = property("loaderRange") as String
    val properties =
        mapOf(
            "version" to version,
            "minecraft" to property("minecraftRange"),
            "forge" to loaderRange,
            "loader" to loaderRange.drop(1).substringBefore("."),
        )
    tasks.named<ProcessResources>("processResources") {
        inputs.properties(properties)
        filesMatching("META-INF/mods.toml") { expand(properties) }
    }
}
