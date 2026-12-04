rootProject.name = "Nimbat"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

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

plugins {
    // Lets Compose Hot Reload download the JetBrains Runtime it runs on
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":feature:beam")
include(":feature:find_it")
include(":feature:breathe")
include(":feature:guard")
include(":core")
include(":feature:how_far")
include(":feature:home")
include(":feature:join")
include(":feature:lab")
include(":androidApp")
include(":feature:main_shell")
include(":feature:settings")
include(":feature:wave")
include(":desktopApp")
include(":sound")
include(":testing")
include(":shared")
include(":webApp")
include(":feature:onboarding")
