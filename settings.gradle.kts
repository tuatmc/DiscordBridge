pluginManagement {
    repositories {
        exclusiveContent {
            forRepository { maven("https://maven.fabricmc.net/") }
            filter { includeGroupAndSubgroups("net.fabricmc") }
        }
        gradlePluginPortal()
    }
}

rootProject.name = "DiscordNotify"

include("core:java8", "core:java21")

for (runtime in listOf("Fabric", "Forge", "NeoForge")) {
    rootDir.resolve(runtime)
        .listFiles { directory -> directory.resolve("gradle.properties").isFile }
        ?.forEach { include("$runtime:${it.name}") }
}
