import net.minecraftforge.gradle.ForgeGradleExtension
import net.minecraftforge.gradle.MinecraftExtensionForProject
import net.minecraftforge.gradle.shadow.net.minecraftforge.gradleutils.shared.ToolsExtension

plugins {
    alias(libs.plugins.forge.gradle) apply false
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "net.minecraftforge.gradle")
    apply(from = rootProject.file("gradle/mod.gradle.kts"))

    val main = the<SourceSetContainer>().named("main")
    val minecraft = the<MinecraftExtensionForProject>()
    val forgeGradle = the<ForgeGradleExtension>()
    val mixinConfig = "discordbridge.mixins.json"
    val isObfuscated = name == "1.21.1"

    @Suppress("UNCHECKED_CAST")
    val pinnedVersions = extra["pinnedVersions"] as Map<String, String>

    the<ToolsExtension>().configure("slimelauncher") {
        javaLauncher = the<JavaToolchainService>().launcherFor(the<JavaPluginExtension>().toolchain)
    }

    if (isObfuscated) minecraft.mappings("official", name)

    minecraft.runs {
        configureEach {
            workingDir = layout.projectDirectory.dir("run")
            args("--mixin.config=$mixinConfig")
            mods.register("discordbridge") { source(main.get()) }
        }
        register("client")
        register("server") { args("--nogui") }
    }

    repositories {
        minecraft.mavenizer(this)
        maven(forgeGradle.forgeMaven)
        maven(forgeGradle.minecraftLibsMaven)
    }

    dependencies {
        "implementation"(minecraft.dependency("net.minecraftforge:forge:${pinnedVersions["forge"]}"))
    }

    // 開発環境のFMLはModが1つのディレクトリに揃っていないと読み込めない
    val processResources = tasks.named<ProcessResources>("processResources") {
        from(tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory })
    }
    (main.get().output.classesDirs as ConfigurableFileCollection).setFrom(processResources)

    tasks.named<Jar>("jar") {
        manifest.attributes("MixinConfigs" to mixinConfig)
    }
}
