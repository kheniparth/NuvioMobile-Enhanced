plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.androidTest) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.sentry.android.gradle) apply false
    alias(libs.plugins.sentry.jvm.gradle) apply false
}

// Compiles every app target this host can build. Kotlin fails when shared code has an `expect` that one
// platform lacks, so a feature missing on Android, Windows/macOS (desktop) or iOS breaks this task
// instead of shipping on only some platforms. Android app builds run the desktop part too (androidApp).
tasks.register("checkAllPlatforms") {
    group = "verification"
    description = "Compiles the shared app for every target buildable on this host."
    dependsOn(":composeApp:compileAndroidMain", ":composeApp:compileKotlinDesktop")
    if (System.getProperty("os.name").contains("mac", ignoreCase = true)) {
        dependsOn(":composeApp:compileKotlinIosArm64")
    }
}
