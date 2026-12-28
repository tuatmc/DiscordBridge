plugins {
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

sourceSets.main { java.srcDir(rootProject.file("core/shared/src/main/java")) }

dependencies {
    compileOnly(libs.gson.java8)
    compileOnly(libs.log4j.java8)
    compileOnly(libs.night.config.core)
    compileOnly(libs.night.config.toml)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 8
    // JDK 21 warns that release 8 is obsolete
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-options", "-Werror"))
}
