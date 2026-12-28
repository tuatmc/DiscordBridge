import groovy.json.JsonOutput
import java.lang.module.ModuleDescriptor.Version

/** Collects the mixins into a config. */
@CacheableTask
abstract class GenerateMixinConfig : DefaultTask() {
    @get:InputFiles
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mixinSources: ConfigurableFileCollection

    @get:Input
    abstract val mixinPackage: Property<String>

    @get:Input
    abstract val fileName: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val config = mapOf(
            "required" to true,
            "minVersion" to "0.8",
            "package" to mixinPackage.get(),
            "compatibilityLevel" to "JAVA_21",
            "server" to mixinClasses(),
            "injectors" to mapOf("defaultRequire" to 1),
        )
        outputDirectory.file(fileName).get().asFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(config)))
    }

    private fun mixinClasses(): List<String> {
        val prefix = mixinPackage.get() + "."
        val classes = mutableListOf<String>()
        mixinSources.asFileTree.visit {
            if (!isDirectory) classes += path.removeSuffix(".java").replace('/', '.').removePrefix(prefix)
        }
        return classes.sorted()
    }
}

/** Generates a class with the version of the mod. */
@CacheableTask
abstract class GenerateModVersion : DefaultTask() {
    @get:Input
    abstract val modVersion: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = outputDirectory.file("dev/sugawa/discordnotify/generated/ModVersion.java").get().asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package dev.sugawa.discordnotify.generated;

            /** Generated from gradle.properties. */
            public final class ModVersion {
                /** The version of the mod. */
                public static final String VALUE = "${modVersion.get()}";

                private ModVersion() {}
            }
            """.trimIndent() + "\n",
        )
    }
}

/** Key of a loader version, its name in the metadata, and the form of its value. */
class Loader(val key: String, val metadataName: String, val format: String) {
    val minimumKey = "$key.min"
}

val modId = "discordnotify"
val runtimeProject = parent!!
val minecraftVersion = name
val javaVersion = property("java-version").toString()
val propertiesFile = projectDir.resolve("gradle.properties").toRelativeString(rootDir)
val loaders = loadersOf(runtimeProject.name)
val modVersion = rootProject.version.toString()

/** Returns the loaders of this runtime. */
fun loadersOf(runtime: String): List<Loader> {
    val minecraft = minecraftVersion.replace(".", "\\.")
    val number = """\d+\.\d+\.\d+"""
    return when (runtime) {
        "Fabric" -> listOf(
            Loader("fabric-loader", "fabricLoader", number),
            Loader("fabric-api", "fabricApi", """$number\+$minecraft"""),
        )
        "Forge" -> listOf(Loader("forge", "forge", "$minecraft-$number"))
        "NeoForge" -> listOf(
            Loader("neoforge", "neoforge", minecraft.removePrefix("1\\.") + """(\.\d+){1,2}(-beta)?"""),
        )
        else -> throw GradleException("Unknown runtime: $runtime")
    }
}

/** Fails if the value is empty or has another form. */
fun requireFormat(key: String, format: String) {
    val value = findProperty(key)?.toString().orEmpty()
    if (!value.matches(Regex(format))) {
        throw GradleException("$propertiesFile: $key=\"$value\" does not match $format")
    }
}

beforeEvaluate {
    loaders.forEach {
        requireFormat(it.key, it.format)
        requireFormat(it.minimumKey, it.format)
    }
}

/** Joins the loader versions of the build, without the Minecraft version. */
fun loaderVersionLabel(): String =
    loaders.joinToString("-") {
        property(it.key).toString().removePrefix("$minecraftVersion-").removeSuffix("+$minecraftVersion")
    }

/** `<loader>-<Minecraft>-<loader version>`, the end of the jar name and of the version in the jar. */
val buildLabel = "${runtimeProject.name.lowercase()}-$minecraftVersion-${loaderVersionLabel()}"

configure<BasePluginExtension> {
    archivesName = modId
    libsDirectory = rootProject.layout.buildDirectory.dir("libs")
}

tasks.withType<AbstractArchiveTask>().configureEach {
    archiveVersion = "$modVersion-$buildLabel"
}

configure<JavaPluginExtension> {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    disableAutoTargetJvm()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.withType<JavaExec>().configureEach {
    maxHeapSize = "2G"
}

val main = the<SourceSetContainer>().named("main")
val sharedSources = listOf(rootProject.file("core/src/minecraft"), runtimeProject.file("src/main"))
val versionedSources = listOf(
    layersUpToThisVersion(rootProject.file("core/src"), "minecraft-", ""),
    layersUpToThisVersion(runtimeProject.projectDir, "", "src/main"),
)

/** Returns the directories of the versions up to this module, from the oldest. */
fun layersUpToThisVersion(parent: File, prefix: String, sourcePath: String): List<File> {
    val directoryName = Regex(Regex.escape(prefix) + """\d+(\.\d+)+""")
    return parent.listFiles { file -> file.name.matches(directoryName) }.orEmpty()
        .associateBy { Version.parse(it.name.removePrefix(prefix)) }
        .filterKeys { it <= Version.parse(minecraftVersion) }
        .toSortedMap()
        .values
        .map { it.resolve(sourcePath) }
}

/** Leaves out the files that a newer layer has too. */
fun layeredSources(layers: List<File>, kind: String): List<SourceDirectorySet> =
    layers.mapIndexed { index, layer ->
        objects.sourceDirectorySet("$kind-$index", layer.path).apply {
            srcDir(layer.resolve(kind))
            exclude(layers.drop(index + 1).flatMap { relativePaths(it.resolve(kind)) })
        }
    }

fun relativePaths(directory: File): List<String> =
    fileTree(directory).map { it.relativeTo(directory).invariantSeparatorsPath }

val generateMixinConfig = tasks.register<GenerateMixinConfig>("generateMixinConfig") {
    mixinSources.from(main.map { it.java.matching { include("dev/sugawa/$modId/mixin/**/*.java") } })
    mixinPackage = "dev.sugawa.$modId.mixin"
    fileName = "$modId.mixins.json"
    outputDirectory = layout.buildDirectory.dir("generated/mixinConfig")
}

val generateModVersion = tasks.register<GenerateModVersion>("generateModVersion") {
    modVersion = rootProject.version.toString()
    outputDirectory = layout.buildDirectory.dir("generated/modVersion")
}

main.configure {
    java.setSrcDirs(emptyList<File>())
    resources.setSrcDirs(emptyList<File>())
    sharedSources.forEach {
        java.srcDir(it.resolve("java"))
        resources.srcDir(it.resolve("resources"))
    }
    versionedSources.forEach { layers ->
        layeredSources(layers, "java").forEach { java.source(it) }
        layeredSources(layers, "resources").forEach { resources.source(it) }
    }
    java.srcDir(generateModVersion)
    resources.srcDir(generateMixinConfig)
}

val core = configurations.create("core") {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    core(project(":core:java21"))
    "compileOnly"(project(":core:java21"))
}

/** Returns the minimum versions by their names in the metadata. */
fun minimumVersions(): Map<String, String> =
    loaders.associate { it.metadataName to minimumVersion(it).removePrefix("$minecraftVersion-") }

/** Returns the minimum version. Fails if it is newer than the one of the build. */
fun minimumVersion(loader: Loader): String {
    val build = property(loader.key).toString()
    val minimum = property(loader.minimumKey).toString()
    if (Version.parse(minimum) > Version.parse(build)) {
        throw GradleException("$propertiesFile: ${loader.minimumKey}=$minimum is newer than ${loader.key}=$build")
    }
    return minimum
}

tasks.named<ProcessResources>("processResources") {
    val metadata =
        mapOf("version" to "$modVersion+$buildLabel", "minecraft" to minecraftVersion, "java" to javaVersion) +
            minimumVersions()
    inputs.properties(metadata)
    filesMatching(listOf("fabric.mod.json", "META-INF/mods.toml", "META-INF/neoforge.mods.toml")) {
        expand(metadata)
    }
    from(zipTree(core.elements.map { it.single() })) {
        exclude("META-INF/MANIFEST.MF")
        // Forge and NeoForge have config providers of their own
        if (runtimeProject.name != "Fabric") exclude("dev/sugawa/discordnotify/config/toml/**")
    }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE"))
}
