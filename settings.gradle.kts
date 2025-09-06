pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        maven("https://plugins.gradle.org/m2/")
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "A4-MAHSHID"
include(":app")
 