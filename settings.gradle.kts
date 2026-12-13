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
    }
}

rootProject.name = "OmniRetro"

include(":app")
include(":libretrodroid")
project(":libretrodroid").projectDir = file("third_party/LibretroDroid/libretrodroid")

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
