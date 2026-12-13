// Locked versions: refresh with ./gradlew buildEnvironment :app:dependencies :libretrodroid:dependencies --write-locks
buildscript {
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
    }
}

plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0" apply false
}

allprojects {
    dependencyLocking {
        lockAllConfigurations()
        // The libretrodroid sources are a submodule: its lockfile lives here, not inside it.
        if (project.path == ":libretrodroid") {
            lockFile = rootProject.file("libretrodroid.lockfile")
        }
    }
}
