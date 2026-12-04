plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

// Signing values: Gradle property first, then environment variable.
val signingNames =
    mapOf(
        "storeFile" to ("omniretro.storeFile" to "OMNIRETRO_STORE_FILE"),
        "storePassword" to ("omniretro.storePassword" to "OMNIRETRO_STORE_PASSWORD"),
        "keyAlias" to ("omniretro.keyAlias" to "OMNIRETRO_KEY_ALIAS"),
        "keyPassword" to ("omniretro.keyPassword" to "OMNIRETRO_KEY_PASSWORD"),
    )
val signingValues =
    signingNames.mapValues { (_, names) ->
        val fromProperty = providers.gradleProperty(names.first)
        val fromEnvironment = providers.environmentVariable(names.second)
        fromProperty.orElse(fromEnvironment).orNull
    }

android {
    namespace = "dev.neolao.omniretro"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.neolao.omniretro"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }

    signingConfigs {
        create("release") {
            signingValues["storeFile"]?.let { storeFile = file(it) }
            storePassword = signingValues["storePassword"]
            keyAlias = signingValues["keyAlias"]
            keyPassword = signingValues["keyPassword"]
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
    }

    packaging {
        // The core must exist as a file in nativeLibraryDir: LibretroDroid loads it by path.
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += "**/*_libretro_android.so"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

val checkReleaseSigning by tasks.registering {
    val missing = signingNames.filterKeys { signingValues[it] == null }.values
    doLast {
        if (missing.isNotEmpty()) {
            val lines = missing.joinToString("\n") { (property, env) -> "  - $property (or env $env)" }
            throw GradleException("Release signing values missing:\n$lines")
        }
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(checkReleaseSigning)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.github.Swordfish90:LibretroDroid:0.14.0")

    testImplementation("junit:junit:4.13.2")
}
