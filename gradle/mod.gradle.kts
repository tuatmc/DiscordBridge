import groovy.json.JsonOutput
import java.lang.module.ModuleDescriptor.Version
import java.util.Properties

/** Mixinのクラスを集めて設定ファイルを作る. */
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

/** ローダーのバージョンのキーと, メタデータでの名前と, 値の形. */
class Loader(val key: String, val metadataName: String, val format: String) {
    val minimumKey = "$key.min"
}

val modId = "discordbridge"
val runtimeProject = parent!!
val minecraftVersion = name
val javaVersion = property("java-version").toString()
val propertiesFile = projectDir.resolve("gradle.properties").toRelativeString(rootDir)
val loaders = loadersOf(runtimeProject.name)
val modVersion = rootProject.version.toString()

/** このランタイムで使うローダーを返す. */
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

/** 値が空か, 形が違えば失敗する. */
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

/** ビルドに使うローダーのバージョンから,Minecraftのバージョンを除いて`-`でつなぐ. */
fun loaderVersionLabel(): String =
    loaders.joinToString("-") {
        property(it.key).toString().removePrefix("$minecraftVersion-").removeSuffix("+$minecraftVersion")
    }

/** `<ローダー>-<Minecraft>-<ローダーのバージョン>`. jar名と,jarの中の`version`の後ろに付く. */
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

/** このモジュール以前のバージョンのディレクトリを, 古い順に返す. */
fun layersUpToThisVersion(parent: File, prefix: String, sourcePath: String): List<File> {
    val directoryName = Regex(Regex.escape(prefix) + """\d+(\.\d+)+""")
    return parent.listFiles { file -> file.name.matches(directoryName) }.orEmpty()
        .filter { directory ->
            val properties = Properties()
            directory.resolve("gradle.properties").takeIf { it.isFile }?.inputStream()?.use(properties::load)
            // 独立した旧APIのソースを, 後のMinecraftの層へ混ぜない.
            properties.getProperty("source-layer") != "false"
        }
        .associateBy { Version.parse(it.name.removePrefix(prefix)) }
        .filterKeys { it <= Version.parse(minecraftVersion) }
        .toSortedMap()
        .values
        .map { it.resolve(sourcePath) }
}

/** 新しい層に同じパスのファイルがあれば, 古い層のものを除く. */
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
    resources.srcDir(generateMixinConfig)
}

val core = configurations.create("core") {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    core(project(":core"))
    "compileOnly"(project(":core"))
}

/** 利用者に求める最低のバージョンを, メタデータでの名前ごとに返す. */
fun minimumVersions(): Map<String, String> =
    loaders.associate { it.metadataName to minimumVersion(it).removePrefix("$minecraftVersion-") }

/** 最低のバージョンを返す. ビルドに使うバージョンより新しければ失敗する. */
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
    }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE"))
}
