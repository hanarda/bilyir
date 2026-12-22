import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    // shared:* modüllerine DOĞRUDAN bağlan — :shared umbrella'ya asla bağlanma
    // (:shared yalnızca NobetciShared.framework için iOS kapısıdır)
    implementation(project(":shared:domain"))
    implementation(project(":shared:data"))
    implementation(project(":shared:rules-engine"))
    implementation(project(":shared:classification"))
    implementation(project(":shared:ai-inference"))
    implementation(project(":shared:digest"))
    implementation(project(":shared:analytics-privacy"))

    // Android-native Compose — BOM üzerinden versiyon yönetimi
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.koin.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation("org.mockito:mockito-core:5.11.0")
}

android {
    namespace = "com.nobetci"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "com.nobetci"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
