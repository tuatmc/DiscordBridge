import com.gtnewhorizons.retrofuturagradle.mcp.ReobfuscatedJar
import org.apache.tools.ant.filters.ReplaceTokens
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.LibraryElements
import org.gradle.api.attributes.Usage
import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    `java-library`
    alias(libs.plugins.retrofutura.gradle)
    alias(libs.plugins.shadow)
}

description = "DiscordBridge for GTNH's modern Java Forge 1.7.10 runtime."

val supportedForgeVersion = "1.7.10-10.13.4.1614"
require(property("forge") == supportedForgeVersion && property("forge.min") == supportedForgeVersion) {
    "RetroFuturaGradle's 1.7.10 toolchain requires Forge 10.13.4.1614."
}
val javaVersion = property("java-version").toString().toInt()
require(javaVersion >= 21) { "The shared DiscordBridge core requires Java 21 or later." }
val buildLabel = "forge-1.7.10-${supportedForgeVersion.removePrefix("1.7.10-")}"
val modVersion = rootProject.version.toString()

base {
    archivesName.set("discordbridge")
    libsDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
}

tasks.withType<AbstractArchiveTask>().configureEach {
    archiveVersion.set("$modVersion-$buildLabel")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))

minecraft {
    mcVersion.set("1.7.10")
    javaCompatibilityVersion.set(21)
    jvmLanguageVersion.set(JavaLanguageVersion.of(javaVersion))
}

listOf("compileJava", "compileTestJava").forEach { name ->
    tasks.named<JavaCompile>(name) {
        options.encoding = "UTF-8"
        options.release.set(21)
    }
}

// Forge's development sources reference Java 8 APIs such as Pack200. The
// adapter still targets Java 21; only the generated Minecraft SDK uses ct.sym 8.
tasks.named<JavaCompile>("compilePatchedMcJava") {
    options.release.set(8)
}

repositories {
    maven("https://nexus.gtnewhorizons.com/repository/public/")
    mavenCentral()
}

// Keep all bundled libraries private: 1.7.10 ships older Gson and logging APIs.
val bundled: Configuration = configurations.create("bundled") {
    isCanBeConsumed = false
    isCanBeResolved = true
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
    }
}

listOf("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath").forEach {
    configurations.named(it) { extendsFrom(bundled) }
}

dependencies {
    bundled(project(":core"))
    bundled(project(":config-file"))
    bundled(libs.gson)
    bundled(libs.slf4j.api)
    bundled(libs.night.config.core)
    bundled(libs.night.config.toml)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.processResources {
    val metadata = mapOf("modVersion" to "$modVersion+$buildLabel")
    inputs.properties(metadata)
    val noticeTokens = mapOf(
        "NIGHT_CONFIG_VERSION" to libs.versions.night.config.get(),
        "GSON_VERSION" to libs.versions.gson.get(),
    )
    val noticePattern = "**/NOTICE.txt"
    inputs.property("noticeTokens", noticeTokens)
    inputs.property("noticePattern", noticePattern)
    filesMatching("mcmod.info") {
        expand(metadata)
    }
    filesMatching(noticePattern) {
        filter<ReplaceTokens>("tokens" to noticeTokens)
    }
    from(rootProject.file("LICENSE"))
    from(rootProject.file("Fabric/licenses")) {
        into("licenses")
        exclude("**/NOTICE.txt")
    }
    from(layout.projectDirectory.dir("licenses")) { into("licenses") }
}

val intermediateJars = layout.buildDirectory.dir("intermediates/jars")

tasks.jar {
    archiveClassifier.set("dev-preshadow")
    destinationDirectory.set(intermediateJars)
}

tasks.shadowJar {
    configurations.set(listOf(bundled))
    archiveClassifier.set("dev")
    destinationDirectory.set(intermediateJars)
    relocate("com.google.gson", "dev.sugawa.discordbridge.libs.gson")
    relocate("org.slf4j", "dev.sugawa.discordbridge.libs.slf4j")
    relocate("com.electronwill.nightconfig", "dev.sugawa.discordbridge.libs.nightconfig")
    exclude("module-info.class", "META-INF/versions/**", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    mergeServiceFiles()
}

tasks.named<ReobfuscatedJar>("reobfJar") {
    inputJar.set(tasks.shadowJar.flatMap { it.archiveFile })
    destinationDirectory.set(base.libsDirectory)
}

tasks.assemble { dependsOn("reobfJar") }

tasks.test { useJUnitPlatform() }

// The optional console probe is built separately and never enters the mod jar.
val mainSourceSet = sourceSets.main.get()
val smokeTest = sourceSets.create("smokeTest") {
    compileClasspath += mainSourceSet.output + mainSourceSet.compileClasspath
    runtimeClasspath += output + compileClasspath
}

tasks.named<JavaCompile>(smokeTest.compileJavaTaskName) {
    options.encoding = "UTF-8"
    options.release.set(21)
}

val smokeOutput = layout.buildDirectory.dir("smoke-test")
tasks.register<Jar>("smokeProbeJar") {
    group = "verification"
    description = "Builds the separate, non-distributable GTNH console probe."
    from(smokeTest.output)
    archiveBaseName.set("discordbridge-smoke-probe")
    archiveClassifier.set("dev")
    destinationDirectory.set(smokeOutput)
}

// RFG's reobf<JarTaskName> rule creates this task only when requested.
tasks.withType<ReobfuscatedJar>().configureEach {
    if (name == "reobfSmokeProbeJar") {
        destinationDirectory.set(smokeOutput)
        referenceClasspath.from(mainSourceSet.output)
    }
}
