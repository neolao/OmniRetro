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
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") {
            content { includeGroup("com.github.Swordfish90") }
        }
    }
}

rootProject.name = "OmniRetro"

include(":app")

// Patched versions forced over vulnerable ones, on every project's build tools and dependencies alike.
val securityOverrides = java.util.Properties()
file("gradle/security-overrides.properties").inputStream().use { securityOverrides.load(it) }

fun forcePatchedVersions(configuration: Configuration) {
    configuration.resolutionStrategy.eachDependency {
        val forced =
            securityOverrides.getProperty("${requested.group}:${requested.name}")
                ?: securityOverrides.getProperty(requested.group)
        if (forced != null) {
            useVersion(forced)
            because("security override, see gradle/security-overrides.properties")
        }
    }
}

gradle.beforeProject {
    buildscript.configurations.configureEach { forcePatchedVersions(this) }
    configurations.configureEach { forcePatchedVersions(this) }
}
