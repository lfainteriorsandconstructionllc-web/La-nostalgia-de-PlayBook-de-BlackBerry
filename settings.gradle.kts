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

rootProject.name = "BBPlayBookTabletSuite"
include(
    ":app",
    ":design-system",
    ":launcher-playbook",
    ":app-calculator",
    ":app-clock",
    ":app-calendar",
    ":app-messages-hub",
    ":app-contacts",
    ":app-notes-memos",
    ":app-media-gallery",
    ":app-file-browser",
    ":app-browser-shell"
)
