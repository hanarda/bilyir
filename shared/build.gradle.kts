/**
 * :shared — NobetciShared.framework Umbrella Modülü
 *
 * Bu modül YALNIZCA iOS framework çıktısı üretmek içindir.
 * Android hedefi yoktur; androidApp bu modüle BAĞLANMAZ.
 *
 * androidApp → shared:domain, shared:classification, ... (doğrudan)
 * iosApp     → NobetciShared.framework (bu modül üzerinden)
 */
plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    // SADECE iOS hedefleri — kasıtlı olarak Android hedefi YOK
    iosArm64()
    iosSimulatorArm64()

    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget> {
        binaries.framework {
            baseName = "NobetciShared"
            isStatic = true

            // Tüm shared:* modüllerinin public API'lerini framework header'ına export et.
            // NOT: export() yalnızca api() ile declare edilmiş bağımlılıklara çalışır.
            export(project(":shared:domain"))
            export(project(":shared:classification"))
            export(project(":shared:ai-inference"))
            export(project(":shared:data"))
            export(project(":shared:rules-engine"))
            export(project(":shared:digest"))
            export(project(":shared:analytics-privacy"))
        }
    }

    sourceSets {
        commonMain.dependencies {
            // api() zorunlu — export() sadece api() bağımlılıklarını header'a yansıtır
            api(project(":shared:domain"))
            api(project(":shared:classification"))
            api(project(":shared:ai-inference"))
            api(project(":shared:data"))
            api(project(":shared:rules-engine"))
            api(project(":shared:digest"))
            api(project(":shared:analytics-privacy"))
        }
    }
}
