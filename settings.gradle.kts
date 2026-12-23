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
include(":benchmarks")
include(":core:model")
include(":core:common")
include(":core:analytics")
include(":core:remoteconfig")
include(":core:database")
include(":core:datastore")
include(":core:session")
include(":core:network")
include(":core:socket")
include(":core:data")
include(":core:domain")
include(":core:designsystem")
include(":core:testing")
include(":core:payment")
include(":core:ads")
include(":core:location")
include(":core:alarm")
include(":core:audio")
include(":core:navigation")
include(":core:fcm")
include(":feature:auth:api")
include(":feature:auth:impl")
include(":feature:planix:api")
include(":feature:planix:impl")
include(":feature:workspace:api")
include(":feature:workspace:impl")
include(":feature:profile:api")
include(":feature:profile:impl")
include(":feature:channel:api")
include(":feature:channel:impl")
include(":feature:camera:api")
include(":feature:camera:impl")
include(":feature:home:api")
include(":feature:home:impl")
include(":feature:settings:impl")
include(":feature:dm:api")
include(":feature:dm:impl")
include(":feature:conversation-settings:api")
include(":feature:conversation-settings:impl")
include(":feature:alarm:api")
include(":feature:alarm:impl")
include(":feature:payment:api")
include(":feature:payment:impl")
include(":feature:map:api")
include(":feature:map:impl")
include(":feature:share:api")
include(":feature:share:impl")
include(":feature:notification:impl")
include(":feature:widget:impl")
include(":feature:shortcut:api")
include(":feature:shortcut:impl")
include(":feature:recorder:api")
include(":feature:recorder:impl")
