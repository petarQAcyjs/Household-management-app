pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("com.google.gms.google-services") version "4.6.0"
    }
}

// Note: dependencyResolutionManagement је означен као @Incubating (експериментални),
// али је стандардан приступ у модерним Gradle пројектима за управљање зависностима.
// Упозорење се може игнорисати док функција не постане стабилна у будућим верзијама Gradle-а.
@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven(url = "https://jitpack.io")
    }
}

rootProject.name = "Smrdici"
include(":app")
include(":app:games")
