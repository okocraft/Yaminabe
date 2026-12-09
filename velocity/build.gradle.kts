plugins {
    alias(libs.plugins.velocityPlugin)
}

apply(from = rootProject.file("gradle/merge-languages.gradle.kts"))

repositories {
    mavenCentral()
}

velocityPlugin {
    velocity(libs.velocity)
    jarName = "Yaminabe-Velocity-${project.version}"
}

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
