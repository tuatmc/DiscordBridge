import net.fabricmc.loom.api.LoomGradleExtensionAPI
import org.apache.tools.ant.filters.ReplaceTokens
import org.gradle.util.GradleVersion

subprojects {
    // Obfuscated versions, which are those before 26.1, use fabric-loom-remap
    listOf("net.fabricmc.fabric-loom", "net.fabricmc.fabric-loom-remap").forEach {
        pluginManager.withPlugin(it) {
            apply(from = rootProject.file("gradle/mod.gradle.kts"))
            addFabric(remap = it.endsWith("remap"))
            registerMod()
            includeNightConfig()
            includeNightConfigLicense()
            widenAccess()
            fillModJson()
            if (isNewestVersion()) testSharedCode()
        }
    }
}

fun Project.addFabric(remap: Boolean) {
    val loader = "net.fabricmc:fabric-loader:${extra["loader"]}"
    val api = "net.fabricmc.fabric-api:fabric-api:${extra["fabricApi"]}"
    val minecraft = "com.mojang:minecraft:${extra["minecraft"]}"
    val loom = the<LoomGradleExtensionAPI>()
    dependencies {
        "minecraft"(minecraft)
        if (remap) "mappings"(loom.officialMojangMappings())
        listOf(loader, api).forEach { (if (remap) "modImplementation" else "implementation")(it) }
    }
}

fun Project.registerMod() {
    the<LoomGradleExtensionAPI>().mods.register("discordnotify") { sourceSet(the<SourceSetContainer>()["main"]) }
}

fun Project.includeNightConfig() {
    dependencies {
        listOf(rootProject.libs.night.config.core, rootProject.libs.night.config.toml).forEach {
            "implementation"(it)
            "include"(it)
        }
    }
}

fun Project.includeNightConfigLicense() {
    val tokens = mapOf("NIGHT_CONFIG_VERSION" to rootProject.libs.versions.night.config.get())
    tasks.named<Jar>("jar") {
        inputs.property("noticeTokens", tokens)
        from(rootProject.file("licenses/night-config")) {
            into("licenses/night-config")
            filesMatching("NOTICE.txt") { filter<ReplaceTokens>("tokens" to tokens) }
        }
    }
}

/** Access widener of the module, if it needs one. */
fun Project.accessWidener() = file("src/main/resources/discordnotify.accesswidener").takeIf { it.isFile }

fun Project.widenAccess() {
    val widener = accessWidener() ?: return
    the<LoomGradleExtensionAPI>().accessWidenerPath = widener
    val environment = "\"environment\": \"server\","
    val entry = "$environment\n  \"accessWidener\": \"${widener.name}\","
    tasks.named<ProcessResources>("processResources") {
        inputs.property("accessWidener", entry)
        filesMatching("fabric.mod.json") { filter { it.replace(environment, entry) } }
    }
}

fun Project.fillModJson() {
    val properties =
        mapOf(
            "version" to version,
            "minecraft" to fabricRange("minecraft"),
            "loader" to fabricRange("loader"),
            "fabricApi" to fabricRange("fabricApi"),
            "java" to extra["javaLevel"],
        )
    tasks.named<ProcessResources>("processResources") {
        inputs.properties(properties)
        filesMatching("fabric.mod.json") { expand(properties) }
    }
}

/** Writes the declared range in the form of Fabric. The trailing hyphen also excludes the snapshots of that version. */
fun Project.fabricRange(name: String): String {
    val range = property("${name}Range") as String
    val bounds = range.trim('[', ']', '(', ')').split(",")
    if (bounds.size == 1) return bounds.single()
    val (oldest, limit) = bounds
    return when {
        limit.isEmpty() -> ">=$oldest"
        range.endsWith("]") -> ">=$oldest <=$limit"
        else -> ">=$oldest <$limit-"
    }
}

/** Is this the newest module for core/java21? */
fun Project.isNewestVersion() =
    parent!!.childProjects.values.filter { it.property("core") == "java21" }.maxBy { GradleVersion.version(it.name) } == this

/** Tests the code that needs Minecraft in only one version, so that the same tests do not run repeatedly. */
fun Project.testSharedCode() {
    the<SourceSetContainer>()["test"].java.srcDir(rootProject.file("Fabric/java21/src/test/java"))
    dependencies {
        "testImplementation"(platform(rootProject.libs.junit.bom))
        "testImplementation"(rootProject.libs.junit.jupiter)
        "testRuntimeOnly"(rootProject.libs.junit.launcher)
    }
    tasks.named<Test>("test") { useJUnitPlatform() }
}
