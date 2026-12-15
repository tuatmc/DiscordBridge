pluginManagement {
    repositories {
        exclusiveContent {
            forRepository { maven("https://maven.fabricmc.net/") }
            filter { includeGroupAndSubgroups("net.fabricmc") }
        }
        gradlePluginPortal()
    }
}

rootProject.name = "DiscordBridge"

include("core")

for (runtime in listOf("Fabric", "Forge", "NeoForge")) {
    for (minecraft in listOf("26.3", "26.2", "26.1.2", "1.21.1")) {
        include("$runtime:$minecraft")
    }
}
