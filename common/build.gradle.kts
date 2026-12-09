plugins {
    `java-library`
    alias(libs.plugins.jcommon)
}

jdk { release = 25 }

tests {
    junit(libs.junit.bom)
    mockito(libs.mockito)
}

dependencies {
    compileOnlyApi(libs.adventure.api)
    compileOnlyApi(libs.annotations)
    compileOnlyApi(libs.brigadier)
    compileOnlyApi(libs.configurate.yaml)
    compileOnlyApi(libs.slf4j.api)

    implementation(libs.mcmsgdef)

    testImplementation(libs.junit.jupiter)

    testImplementation(libs.adventure.api)
    testImplementation(libs.adventure.minimessage)
    testImplementation(libs.brigadier)
    testImplementation(libs.configurate.yaml)
    testRuntimeOnly(libs.slf4j.simple)
}
