plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.sqldelight) apply false
}

// ktlint'i tüm alt projelere uygula
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set("1.5.0")
        android.set(
            project.plugins.hasPlugin("com.android.application") ||
                project.plugins.hasPlugin("com.android.kotlin.multiplatform.library")
        )
        outputToConsole.set(true)
        ignoreFailures.set(false)
        filter {
            exclude { element ->
                val path = element.file.path.replace('\\', '/')
                path.contains("/generated/") || path.contains("/build/") || path.contains("generated")
            }
        }
    }
}