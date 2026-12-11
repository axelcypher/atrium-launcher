pluginManagement {
    repositories {
        google()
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

rootProject.name = "atrium-launcher"

// core: reines Kotlin (JVM) ohne Android, die testbare Logik (Suche, Sortierung, später Kana und Kalender).
// app:  die Launcher-App selbst; Activities und Compose sind nur Klebstoff (docs/architecture.md).
include(":core", ":app")
