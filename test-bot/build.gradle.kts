import net.perfectdreams.i18nhelper.plugin.GenerateI18nKeysTask

plugins {
    kotlin("jvm")
    id("net.perfectdreams.i18nhelper.plugin")
    application
}

repositories {
    mavenCentral()
    maven("https://repo.perfectdreams.net")
}

dependencies {
    implementation(project(":"))
    implementation("org.apache.commons:commons-text:1.15.0")
    implementation("ch.qos.logback:logback-classic:1.5.32")
}

// The keys are generated from the default language, the other languages only translate them
val generateI18nKeys = tasks.register<GenerateI18nKeysTask>("generateI18nKeys") {
    generatedPackage.set("net.perfectdreams.interaktions.testbot.i18n")
    languageSourceFolder.set(file("src/main/resources/languages/en/"))
    languageTargetFolder.set(layout.buildDirectory.dir("generated/languages"))
    translationLoadTransform.set { _, map -> map }
}

kotlin {
    sourceSets.main {
        kotlin.srcDir(generateI18nKeys)
    }
}

application {
    mainClass.set("net.perfectdreams.interaktions.testbot.TestBotLauncherKt")
}
