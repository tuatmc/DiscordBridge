plugins {
    base
    checkstyle
    alias(libs.plugins.spotless)
}

val sourceDirectories = subprojects.map { it.projectDir.resolve("src") } + file("core/shared/src")
val javaSources = files(sourceDirectories.map { fileTree(it) { include("**/*.java") } })

repositories.mavenCentral()

spotless {
    java {
        target(javaSources)
        palantirJavaFormat(libs.versions.palantir.java.format.get())
        removeUnusedImports()
    }
}

checkstyle {
    toolVersion = libs.versions.checkstyle.get()
    configFile = file("gradle/checkstyle.xml")
    maxWarnings = 0
}

val lint = tasks.register<Checkstyle>("lint") {
    source(javaSources)
    classpath = files()
}
tasks.check { dependsOn(lint) }

subprojects {
    repositories.mavenCentral()
}
