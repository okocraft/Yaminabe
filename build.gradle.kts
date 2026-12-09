plugins {
    // Applied in the modules: loaded here once, so that the modules share the plugin classes (and Spotless' build service)
    alias(libs.plugins.jcommon) apply false
    alias(libs.plugins.paperNms) apply false
    alias(libs.plugins.velocityPlugin) apply false
}
