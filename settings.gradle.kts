pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://repo.terradevelopment.net/repository/maven-releases") {
            // https://maven.galacticraft.net/repository/maven-releases
            name = "Galacticraft"
            content {
                includeGroup("dev.galacticraft")
            }
        }
        maven("https://maven.fabricmc.net") {
            name = "Fabric"
        }
        maven("https://maven.neoforged.net/releases") {
            name = "NeoForge"
        }
    }
}

plugins {
    // required by neoforge
    id("org.gradle.toolchains.foojay-resolver-convention") version("1.0.0")
}

rootProject.name = "DynamicDimensions"

include("common")
include("fabric")
include("neoforge")
include("minecraftforge")
project(":common").name = "common"
project(":fabric").name = "fabric"
project(":neoforge").name = "neoforge"
project(":minecraftforge").name = "minecraftforge"
