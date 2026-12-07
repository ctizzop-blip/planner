pluginManagement {
    repositories {
        google()
        // Google's mirror of Maven Central (same artifacts; avoids Central's rate limits on CI).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google's mirror of Maven Central (same artifacts; avoids Central's rate limits on CI).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}
rootProject.name = "Planner"
include(":app")
