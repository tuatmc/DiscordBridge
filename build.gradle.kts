import com.diffplug.gradle.spotless.SpotlessExtension

plugins {
    alias(libs.plugins.spotless) apply false
}

val palantirJavaFormat = libs.versions.palantir.java.format.get()
val checkstyleVersion = libs.versions.checkstyle.get()

subprojects {
    apply(plugin = "base")
    apply(plugin = "checkstyle")
    apply(plugin = "com.diffplug.spotless")

    repositories.mavenCentral()

    extensions.configure<SpotlessExtension> {
        java {
            target("src/**/*.java")
            palantirJavaFormat(palantirJavaFormat)
            removeUnusedImports()
        }
    }

    extensions.configure<CheckstyleExtension> {
        toolVersion = checkstyleVersion
        configFile = rootProject.file("gradle/checkstyle.xml")
        maxWarnings = 0
        sourceSets = emptyList()
    }

    val lint = tasks.register<Checkstyle>("lint") {
        source("src")
        include("**/*.java")
        classpath = files()
    }
    tasks.named("check") { dependsOn(lint) }
}
