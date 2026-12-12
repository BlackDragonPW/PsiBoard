// Maven Central answered 403 to the GitHub runner, so mirrors are listed first.

pluginManagement {
    repositories {
        google()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        maven(url = "https://maven.aliyun.com/repository/central")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        maven(url = "https://maven.aliyun.com/repository/central")
        mavenCentral()
    }
}
rootProject.name = "PsiBoard"
include(":app")
