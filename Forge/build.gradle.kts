import net.minecraftforge.gradle.ForgeGradleExtension
import net.minecraftforge.gradle.MavenizerInstance
import net.minecraftforge.gradle.MinecraftExtensionForProject
import net.minecraftforge.gradle.shadow.net.minecraftforge.gradleutils.shared.ToolsExtension
import net.minecraftforge.renamer.gradle.RenamerExtension
import org.gradle.util.GradleVersion

subprojects {
    pluginManager.withPlugin("net.minecraftforge.gradle") {
        apply(from = rootProject.file("gradle/mod.gradle.kts"))
        addRepositories()
        val forge = addForge()
        if (property("core") == "java8") supportOldForge(forge)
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

fun Project.addForge(): MavenizerInstance {
    val minecraft = the<MinecraftExtensionForProject>()
    if (property("core") == "java8") {
        val mappings = (findProperty("mappings") ?: "official:${extra["minecraft"]}") as String
        minecraft.mappings(mappings.substringBefore(":"), mappings.substringAfter(":"))
    }
    minecraft.accessTransformers.from(accessTransformers())
    val forge = minecraft.dependency("net.minecraftforge:forge:${forgeVersion()}")
    dependencies { "implementation"(forge) }
    return forge
}

/** Forge repeats the Minecraft version at the end for two versions of Minecraft. */
fun Project.forgeVersion(): String {
    val minecraft = extra["minecraft"]
    val version = "$minecraft-${extra["loader"]}"
    return if (minecraft in listOf("1.7.10", "1.8.9")) "$version-$minecraft" else version
}

/** Is the oldest Minecraft of the range older than 1.13? Forge has other metadata there. */
fun Project.isLegacy() = GradleVersion.version(name) < GradleVersion.version("1.13")

/** Legacy Forge reads the file that the manifest names. */
fun Project.accessTransformerName() = if (isLegacy()) "discordnotify_at.cfg" else "accesstransformer.cfg"

/** Access transformer of the module, if it needs one. */
fun Project.accessTransformers() =
    the<SourceSetContainer>()["main"].resources.matching { include("META-INF/${accessTransformerName()}") }

/** Forge before 1.20.6 runs with other names than Mojang's, so the jar that Night Config was added to is renamed. */
fun Project.supportOldForge(forge: MavenizerInstance) {
    if (isLegacy()) declareInCode()
    tasks.named<Jar>("shadowJar") {
        destinationDirectory = layout.buildDirectory.dir("tmp/shadowJar")
        if (hasMixins()) manifest.attributes("MixinConfigs" to "discordnotify.mixins.json")
        if (isLegacy() && !accessTransformers().isEmpty) manifest.attributes("FMLAT" to accessTransformerName())
    }
    renameJar(forge)
}

/**
 * Has the module mixins? They name their targets as in the jar, because a refmap would add descriptors, which change
 * inside the ranges. So they work only in the jar, and development runs leave them out.
 */
fun Project.hasMixins() =
    !the<SourceSetContainer>()["main"].java.matching { include("dev/sugawa/discordnotify/mixin/**") }.isEmpty

fun Project.renameJar(forge: MavenizerInstance) {
    apply(plugin = "net.minecraftforge.renamer")
    val launcher = the<JavaToolchainService>().launcherFor(the<JavaPluginExtension>().toolchain)
    val finalJar = the<BasePluginExtension>().let { it.libsDirectory.file(it.archivesName.map { name -> "$name.jar" }) }
    val renameJar =
        the<RenamerExtension>().classes("renameJar", tasks.named<Jar>("shadowJar")) {
            map.from(forge.toSrgFile)
            libraries.from(configurations["compileClasspath"])
            accessTransformers = true
            additionalArgs.add("--disable-abstract-param")
            // The default is Java 8, which may be missing
            javaLauncher = launcher
            output = finalJar
        }
    tasks.named("assemble") { dependsOn(renameJar) }
}

/** Legacy Forge reads the ranges from the @Mod annotation. Generates constants, so that they are declared only once. */
fun Project.declareInCode() {
    val generateDeclaration =
        tasks.register<Copy>("generateDeclaration") {
            from(rootProject.file("Forge/java8/declaration"))
            into(layout.buildDirectory.dir("generated/declaration"))
            expand(declaredValues())
        }
    the<SourceSetContainer>()["main"].java.srcDir(generateDeclaration)
}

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
    val launcher = "cpw.mods.bootstraplauncher/cpw.mods.bootstraplauncher"
    val isOld = property("core") == "java8"
    val hasModules = GradleVersion.version(name) >= GradleVersion.version("1.17")
    the<MinecraftExtensionForProject>().runs {
        if (isOld) configureEach { extraLibraries(files(tasks.named("librariesForRuns"))) }
        // The launch tool of ForgeGradle cannot see the class that it starts
        if (isOld && hasModules) configureEach { jvmArgs("--add-exports=$launcher=ALL-UNNAMED") }
        register("server") { args("--nogui") }
    }
    // Allows commands to be entered in the server console
    tasks.withType<JavaExec>().configureEach { standardInput = System.`in` }
}

/** Legacy Forge reads mcmod.info, the others mods.toml. */
fun Project.fillMetadata() {
    val properties = declaredValues()
    val unused = if (isLegacy()) "META-INF/mods.toml" else "mcmod.info"
    tasks.named<ProcessResources>("processResources") {
        inputs.properties(properties)
        filesMatching(listOf("META-INF/mods.toml", "mcmod.info")) { expand(properties) }
        exclude(unused)
    }
}

fun Project.declaredValues(): Map<String, Any> {
    val loaderRange = property("loaderRange") as String
    return mapOf(
        "version" to version,
        "minecraft" to property("minecraftRange")!!,
        "forge" to loaderRange,
        "loader" to loaderRange.drop(1).substringBefore("."),
    )
}
