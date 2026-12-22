rootProject.name = "nobetci"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// Android app
include(":androidApp")

// Shared logic modülleri — platform bağımsız iş mantığı
include(":shared:domain")
include(":shared:classification")
include(":shared:ai-inference")
include(":shared:data")
include(":shared:rules-engine")
include(":shared:digest")
include(":shared:analytics-privacy")

// iOS umbrella — NobetciShared.framework üreticisi (SADECE iOS hedefli)
// androidApp bu modüle BAĞLANMAZ; shared:* modüllerine doğrudan bağlanır
include(":shared")