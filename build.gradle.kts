plugins {
    kotlin("jvm") version "2.2.0"
    alias(spigots.plugins.spigot)
}

group = "kr.acog"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()

    spigotRepos {
        papermc()
    }
}

dependencies {
    compileOnly(spigots.paper.api)

    compileOnlySpigot(commons.typst.command.bukkit)
    compileOnlySpigot(commons.typst.command.kotlin)
    compileOnlySpigot(commons.typst.bukkitKotlinSerialization)
    compileOnly(commons.kotlinx.serialization.json)
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(21)
}

spigot {
    authors = listOf("Acogkr")
    name = "plugin-template"
    description = "Paper plugin starter template"
    apiVersion = "1.21"
    main = "kr.acog.plugintemplate.PluginTemplatePlugin"
}
