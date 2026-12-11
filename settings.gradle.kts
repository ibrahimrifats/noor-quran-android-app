pluginManagement {
    includeBuild("build-logic")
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
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Noor Quran"

// The module map: docs/architecture.md explains each one and who may depend on whom.
include(":app")

include(":core:common")
include(":core:model")
include(":core:network")
include(":core:storage")
include(":core:data")
include(":core:audio")
include(":core:recitation")
include(":core:i18n")
include(":core:design")
include(":core:settings")
include(":core:reminders")

include(":feature:home")
include(":feature:reader")
include(":feature:dashboard")
include(":feature:profile")
include(":feature:onboarding")
include(":feature:ramadan")
include(":feature:feedback")
