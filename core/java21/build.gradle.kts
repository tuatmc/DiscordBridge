plugins {
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

sourceSets {
    main { java.srcDir(rootProject.file("core/shared/src/main/java")) }
    test { java.srcDir(rootProject.file("core/shared/src/test/java")) }
}

dependencies {
    listOf(libs.gson, libs.log4j.api, libs.night.config.core, libs.night.config.toml).forEach {
        compileOnly(it)
        testImplementation(it)
    }
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.test {
    useJUnitPlatform()
    // JaConfigExampleTest reads this file
    inputs.file(rootProject.file("docs/config/ja_jp.toml")).withPathSensitivity(PathSensitivity.RELATIVE)
}

/** Generates a class with the version from gradle.properties. */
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

val generateModVersion = tasks.register<GenerateModVersion>("generateModVersion") {
    modVersion = project.version.toString()
    outputDirectory = layout.buildDirectory.dir("generated/modVersion")
}

sourceSets.main { java.srcDir(generateModVersion) }
