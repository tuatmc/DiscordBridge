plugins {
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

dependencies {
    compileOnly(libs.gson)
    compileOnly(libs.slf4j.api)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}
