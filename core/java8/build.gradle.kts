plugins {
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

sourceSets {
    main { java.srcDir(rootProject.file("core/shared/src/main/java")) }
    test { java.srcDir(rootProject.file("core/shared/src/test/java")) }
}

dependencies {
    listOf(libs.gson.java8, libs.log4j.java8, libs.night.config.core, libs.night.config.toml).forEach {
        compileOnly(it)
        testImplementation(it)
    }
    testImplementation(platform(libs.junit.java8))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 8
    // JDK 21 warns that release 8 is obsolete
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-options", "-Werror"))
}

fun Test.runOn(version: Int) {
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(version) }
    useJUnitPlatform()
    // JaConfigExampleTest reads this file
    inputs.file(rootProject.file("docs/config/ja_jp.toml")).withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.test { runOn(8) }

val testOnJava17 = tasks.register<Test>("testOnJava17") {
    description = "Runs the tests on Java 17."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    runOn(17)
}
tasks.check { dependsOn(testOnJava17) }
