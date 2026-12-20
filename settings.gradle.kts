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
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "KoolGPT"
include(":app")
include(":core:common")
include(":core:database")
include(":core:preferences")
include(":core:ui")
include(":domain")
include(":data")
include(":ai:api")
include(":ai:aicore")
include(":ai:llamacpp")
