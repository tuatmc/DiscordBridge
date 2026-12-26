pluginManagement {
    repositories {
        maven("https://nexus.gtnewhorizons.com/repository/public/") {
            content { includeGroupByRegex("com\\.gtnewhorizons(\\..*)?") }
        }
        exclusiveContent {
            forRepository { maven("https://maven.fabricmc.net/") }
            filter { includeGroupAndSubgroups("net.fabricmc") }
        }
        gradlePluginPortal()
    }
}

rootProject.name = "DiscordBridge"

include("core")
include("config-file")

for (runtime in listOf("Fabric", "Forge", "NeoForge")) {
    rootDir.resolve(runtime)
        .listFiles { directory -> directory.resolve("gradle.properties").isFile }
        ?.forEach { include("$runtime:${it.name}") }
}
