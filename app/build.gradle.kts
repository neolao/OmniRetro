plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

/** One release signing value: Gradle property first, then environment variable; blank counts as absent. */
class SigningValue(val property: String, val env: String, val value: String?)

fun signingValue(
    property: String,
    env: String,
): SigningValue {
    val fromProperty = providers.gradleProperty(property).filter { it.isNotBlank() }
    val fromEnvironment = providers.environmentVariable(env).filter { it.isNotBlank() }
    return SigningValue(property, env, fromProperty.orElse(fromEnvironment).orNull)
}

val storeFileValue = signingValue("omniretro.storeFile", "OMNIRETRO_STORE_FILE")
val storePasswordValue = signingValue("omniretro.storePassword", "OMNIRETRO_STORE_PASSWORD")
val keyAliasValue = signingValue("omniretro.keyAlias", "OMNIRETRO_KEY_ALIAS")
val keyPasswordValue = signingValue("omniretro.keyPassword", "OMNIRETRO_KEY_PASSWORD")
val signingValues = listOf(storeFileValue, storePasswordValue, keyAliasValue, keyPasswordValue)

/** The keystore path with a leading ~ expanded; a relative path is taken from the repository root. */
fun keystoreOf(path: String): File {
    if (path == "~" || path.startsWith("~/")) {
        return File(System.getProperty("user.home") + path.removePrefix("~"))
    }
    return rootProject.file(path)
}

val keystore = storeFileValue.value?.let { keystoreOf(it) }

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
            storeFile = keystore
            storePassword = storePasswordValue.value
            keyAlias = keyAliasValue.value
            keyPassword = keyPasswordValue.value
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

// Checked once the task graph is known, before any task runs, and only when a release APK or bundle is signed.
gradle.taskGraph.whenReady {
    val signsRelease = hasTask(":app:packageRelease") || hasTask(":app:signReleaseBundle")
    if (!signsRelease) {
        return@whenReady
    }
    val missing = signingValues.filter { it.value == null }
    if (missing.isNotEmpty()) {
        val lines = missing.joinToString("\n") { "  - ${it.property} (or env ${it.env})" }
        throw GradleException("Release signing values missing:\n$lines")
    }
    if (keystore != null && !keystore.isFile) {
        throw GradleException(
            "Release keystore not found: $keystore (from ${storeFileValue.property} or env ${storeFileValue.env})",
        )
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.github.Swordfish90:LibretroDroid:0.14.0")

    testImplementation("junit:junit:4.13.2")
}
