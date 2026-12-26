plugins {
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

dependencies {
    compileOnly(project(":core"))
    compileOnly(libs.slf4j.api)
    implementation(libs.night.config.core)
    implementation(libs.night.config.toml)

    testImplementation(project(":core"))
    testImplementation(libs.slf4j.api)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.test { useJUnitPlatform() }
