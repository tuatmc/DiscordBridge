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
