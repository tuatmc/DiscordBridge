plugins {
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

dependencies {
    compileOnly(libs.gson)
    compileOnly(libs.slf4j.api)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

/** gradle.properties の version を定数にしたソースを作る. */
@CacheableTask
abstract class GenerateModVersion : DefaultTask() {
    @get:Input
    abstract val modVersion: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = outputDirectory.file("dev/sugawa/discordbridge/ModVersion.java").get().asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package dev.sugawa.discordbridge;

            /** ビルド時に gradle.properties から作られる. */
            public final class ModVersion {
                /** Modのバージョン. */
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
