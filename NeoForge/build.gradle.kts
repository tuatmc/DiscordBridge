import net.neoforged.moddevgradle.dsl.NeoForgeExtension

plugins {
    alias(libs.plugins.neoforge.moddev) apply false
}

subprojects {
    apply(plugin = "net.neoforged.moddev")
    apply(from = rootProject.file("gradle/mod.gradle.kts"))

    val main = the<SourceSetContainer>().named("main")

    configure<NeoForgeExtension> {
        version = property("neoforge").toString()
        runs {
            register("client") { client() }
            register("server") {
                server()
                programArgument("--nogui")
            }
        }
        mods.register("discordbridge") { sourceSet(main.get()) }
    }

    tasks.withType<JavaExec>().configureEach {
        doFirst { standardInput = System.`in` }
    }
}
