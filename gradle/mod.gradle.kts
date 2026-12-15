import groovy.json.JsonOutput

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

val modId = "discordbridge"
val runtimeProject = parent!!
val minecraftVersion = name
val catalog = rootProject.the<VersionCatalogsExtension>().named("libs")

val pinnedVersions =
    listOf("minecraft", "java", "fabric-api", "fabric-loader", "forge", "neoforge").associateWith {
        catalog.findVersion("$it-${minecraftVersion.replace('.', '-')}").get().requiredVersion
    }
extra.set("pinnedVersions", pinnedVersions)

configure<BasePluginExtension> {
    archivesName = "$modId-${runtimeProject.name.lowercase()}-$minecraftVersion"
    libsDirectory = rootProject.layout.buildDirectory.dir("libs")
}

configure<JavaPluginExtension> {
    toolchain.languageVersion = JavaLanguageVersion.of(pinnedVersions.getValue("java"))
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
val sharedSources = listOf(
    rootProject.file("core/src/minecraft"),
    rootProject.file("core/src/minecraft-$minecraftVersion"),
    runtimeProject.file("src/main"),
)

val generateMixinConfig = tasks.register<GenerateMixinConfig>("generateMixinConfig") {
    mixinSources.from(main.map { it.java.matching { include("dev/sugawa/$modId/mixin/**/*.java") } })
    mixinPackage = "dev.sugawa.$modId.mixin"
    fileName = "$modId.mixins.json"
    outputDirectory = layout.buildDirectory.dir("generated/mixinConfig")
}

main.configure {
    sharedSources.forEach {
        java.srcDir(it.resolve("java"))
        resources.srcDir(it.resolve("resources"))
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

tasks.named<ProcessResources>("processResources") {
    val metadata = mapOf(
        "version" to version,
        "minecraft" to minecraftVersion,
        "java" to pinnedVersions.getValue("java"),
        "fabricLoader" to pinnedVersions.getValue("fabric-loader"),
        "forge" to pinnedVersions.getValue("forge").substringAfter('-'),
        "neoforge" to pinnedVersions.getValue("neoforge"),
    )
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
