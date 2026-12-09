rootProject.name = "morphe-albert"

pluginManagement {
    repositories {
        // Only Morphe's registry may supply Morphe plugin coordinates.
        exclusiveContent {
            forRepository {
                maven {
                    name = "MorphePlugins"
                    url = uri("https://maven.pkg.github.com/MorpheApp/registry")
                    credentials {
                        username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                        password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
                    }
                }
            }
            filter { includeGroupByRegex("app\\.morphe(\\..*)?") }
        }
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

plugins {
    id("app.morphe.patches") version "2.1.2"
}

// The upstream settings plugin adds mavenLocal() and unfiltered remote
// repositories. Replace that list after applying the plugin, before resolution.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        clear()
        exclusiveContent {
            forRepository {
                maven {
                    name = "MorphePackages"
                    url = uri("https://maven.pkg.github.com/MorpheApp/registry")
                    credentials {
                        username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                        password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
                    }
                }
            }
            filter { includeGroupByRegex("app\\.morphe(\\..*)?") }
        }
        exclusiveContent {
            forRepository {
                maven {
                    name = "MorpheSmali"
                    url = uri("https://jitpack.io")
                }
            }
            filter { includeGroupByRegex("com\\.github\\.MorpheApp(\\..*)?") }
        }
        mavenCentral()
        google()
    }
}

configure<app.morphe.patches.gradle.SettingsExtension> {
    extensions {
        proguardFiles(rootProject.projectDir.resolve("extensions/proguard-rules.pro").toString())
    }
}
