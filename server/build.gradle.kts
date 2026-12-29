import java.util.Properties

plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    application
}

application { mainClass.set("com.keino.melodynest.ServerKt") }

tasks.named<JavaExec>("run") {
    environment("MELODYNEST_PORT", providers.gradleProperty("melodyNestPort").get())
    val local = rootProject.file("local.properties")
    val settings = Properties()
    if (local.isFile) local.inputStream().use { settings.load(it) }
    val songs = System.getenv("MELODYNEST_SONGS_DIR")
        ?: settings.getProperty("melodynest.songsDir")
        ?: file("songs").absolutePath
    environment("MELODYNEST_SONGS_DIR", songs)
}

dependencies {
    val ktor = "2.3.12"
    implementation("io.ktor:ktor-server-netty-jvm:$ktor")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktor")
    implementation("io.ktor:ktor-server-partial-content-jvm:$ktor")
    implementation("io.ktor:ktor-server-auto-head-response-jvm:$ktor")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:$ktor")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.18")
    testImplementation("io.ktor:ktor-server-test-host-jvm:$ktor")
    testImplementation(kotlin("test-junit"))
}
