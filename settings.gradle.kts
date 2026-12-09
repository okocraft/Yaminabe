pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

// Not in the modules: a module that declares a repository itself would not see the others.
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        // Only what the platform APIs' POMs need from the PaperMC repository; the rest comes from Maven Central.
        maven("https://repo.papermc.io/repository/maven-public/") {
            content {
                includeGroup("io.papermc.paper")
                includeGroup("io.papermc")
                includeGroupAndSubgroups("com.velocitypowered")
                includeGroup("com.mojang")
                includeGroup("net.md-5")
                includeGroupAndSubgroups("net.kyori")
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version ("1.0.0")
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "yaminabe"

addProject("common")
addProject("paper")
addProject("velocity")

fun addProject(name: String) {
    addProject(name, name)
}

fun addProject(name: String, dir: String) {
    include("${rootProject.name}-$name")
    project(":${rootProject.name}-$name").projectDir = file(dir)
}
