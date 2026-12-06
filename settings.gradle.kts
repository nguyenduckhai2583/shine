enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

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

rootProject.name = "Shine"
include(":app")
include(":core:model")
include(":core:common")
include(":core:database")
include(":core:datastore")
include(":core:network")
include(":core:data")
include(":core:domain")
include(":core:designsystem")
include(":core:testing")
include(":core:payment")
include(":core:location")
include(":core:alarm")
include(":feature:auth")
include(":feature:planix")
include(":feature:workspace")
include(":feature:profile")
include(":feature:channel")
include(":feature:camera")
include(":feature:home")
include(":feature:dm")
include(":feature:conversation-settings")
include(":feature:alarm")
include(":feature:payment")
include(":feature:map")
