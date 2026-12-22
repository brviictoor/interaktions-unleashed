plugins {
    `java-library`
    `maven-publish`
    kotlin("jvm") version "2.3.10"
    kotlin("plugin.serialization") version "2.3.10"
    // Only used by test-bot to generate its translation keys
    id("net.perfectdreams.i18nhelper.plugin") version "0.0.8" apply false
}

group = "me.hechfx"
version = "2.0.1-SNAPSHOT"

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
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-hocon:1.10.0")
    implementation("com.ibm.icu:icu4j:78.1")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")

    testImplementation(kotlin("test"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    withSourcesJar()
    // Bytecode for Java 21, the minimum of harmonylogging, whatever JDK runs the build
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

tasks.test {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = "interaktions-unleashed"
            from(components["java"])

            pom {
                name.set("InteraKTions Unleashed")
                description.set("Slash commands and legacy message commands for JDA bots, made by MrPowerGamerBR")
                url.set("https://github.com/brviictoor/interaktions-unleashed")
                licenses {
                    license {
                        name.set("GNU Affero General Public License v3.0")
                        url.set("https://www.gnu.org/licenses/agpl-3.0.html")
                    }
                }
            }
        }
    }

    repositories {
        maven {
            name = "PerfectDreams"
            url = uri("https://repo.perfectdreams.net/")
            credentials {
                username = System.getenv("PERFECTDREAMS_USERNAME") ?: ""
                password = System.getenv("PERFECTDREAMS_PASSWORD") ?: ""
            }
        }
    }
}
