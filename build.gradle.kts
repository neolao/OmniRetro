// Locked versions: refresh with ./gradlew buildEnvironment :app:dependencies --write-locks
buildscript {
    val overrides = java.util.Properties()
    file("gradle/security-overrides.properties").inputStream().use { overrides.load(it) }
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
        resolutionStrategy.eachDependency {
            val forced =
                overrides.getProperty("${requested.group}:${requested.name}")
                    ?: overrides.getProperty(requested.group)
            if (forced != null) {
                useVersion(forced)
                because("security override, see gradle/security-overrides.properties")
            }
        }
    }
}

plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0" apply false
}

val securityOverrides = java.util.Properties()
file("gradle/security-overrides.properties").inputStream().use { securityOverrides.load(it) }

allprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            val forced =
                securityOverrides.getProperty("${requested.group}:${requested.name}")
                    ?: securityOverrides.getProperty(requested.group)
            if (forced != null) {
                useVersion(forced)
                because("security override, see gradle/security-overrides.properties")
            }
        }
    }
}
