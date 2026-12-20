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

rootProject.name = "lock-it"

include(":app")
include(":core:designsystem")
include(":core:model")
include(":core:data")
include(":core:security")
include(":core:common")
include(":feature:onboarding")
include(":feature:home")
include(":feature:apps")
include(":feature:customlock")
include(":feature:settings")
include(":feature:lockscreen")
include(":engine")
