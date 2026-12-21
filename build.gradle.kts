plugins {
    `java-library`
    kotlin("jvm") version "2.3.10"
    kotlin("plugin.serialization") version "2.3.10"
    id("net.perfectdreams.i18nhelper.plugin") version "0.0.8"
}

repositories {
    mavenCentral()
    maven("https://repo.perfectdreams.net")
}

dependencies {
    api("net.dv8tion:JDA:6.8.0")
    api("club.minnced:jda-ktx:0.15.0")
    api("net.perfectdreams.i18nhelper:core:0.0.8")
    implementation("net.perfectdreams.harmony.logging:harmonylogging-slf4j:1.0.3")
    implementation("org.yaml:snakeyaml:2.7")
    implementation("com.charleskorn.kaml:kaml:0.104.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("com.ibm.icu:icu4j:78.1")
    implementation("com.github.kevinsawicki:http-request:6.0")
    implementation("com.google.guava:guava:33.8.0-jre")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")
    implementation("org.apache.commons:commons-lang3:3.22.0")
    implementation("commons-codec:commons-codec:1.23.0")
    implementation("commons-io:commons-io:2.22.0")
    implementation("org.apache.commons:commons-text:1.15.0")
    implementation("org.apache.commons:commons-collections4:4.4")
    implementation("ch.qos.logback:logback-classic:1.6.10")
}
