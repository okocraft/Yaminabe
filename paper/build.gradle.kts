plugins {
    alias(libs.plugins.paperNms)
}

apply(from = rootProject.file("gradle/merge-languages.gradle.kts"))

repositories {
    mavenCentral()
}

paperPlugin {
    paper(libs.paper)
    paperDescriptor()
    jarName = "Yaminabe-Paper-${project.version}"
}

// The server's internals are used by the tests (the test server) only.
paperNms { inTestsOnly() }

tests {
    junit(libs.junit.bom)
    mockito(libs.mockito)
}

dependencies {
    implementation(projects.yaminabeCommon)
    implementation(libs.mcmsgdef)

    testImplementation(libs.junit.jupiter)

    testImplementation(libs.adventure.api)
    testImplementation(libs.adventure.minimessage)
    testImplementation(libs.brigadier)
    testImplementation(libs.configurate.yaml)
    testRuntimeOnly(libs.slf4j.simple)
}

tasks {
    test {
        // Bootstrapping a server replaces the standard streams with ones that log through slf4j, so the logger has to
        // hold on to the original streams beforehand, or writing a log line recurses until the stack overflows.
        systemProperty("org.slf4j.simpleLogger.cacheOutputStream", "true")
        // Lets TestServerExtension set the server up before any test touches an item.
        systemProperty("junit.jupiter.extensions.autodetection.enabled", "true")
    }

    runServer {
        systemProperty("com.mojang.eula.agree", "true")
        systemProperty("paper.disable-plugin-rewriting", "true")

        downloadPlugins {
            // See https://luckperms.net/download
            url("https://download.luckperms.net/1668/bukkit/loader/LuckPerms-Bukkit-5.5.81.jar")
        }
    }
}

tasks.processResources {
    // The loader downloads the same Configurate version that the plugin is compiled against.
    val configurateVersion = libs.versions.configurate.get()
    inputs.property("configurateVersion", configurateVersion)
    filesMatching("configurate-yaml-version.txt") {
        expand("version" to configurateVersion)
    }
}
