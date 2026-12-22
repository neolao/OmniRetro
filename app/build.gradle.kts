plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

class SigningValue(
    val property: String,
    val env: String,
    val value: String?,
)

fun signingValue(
    property: String,
    env: String,
): SigningValue {
    val fromProperty = providers.gradleProperty(property).filter { it.isNotBlank() }
    val fromEnvironment = providers.environmentVariable(env).filter { it.isNotBlank() }
    return SigningValue(property, env, fromProperty.orElse(fromEnvironment).orNull)
}

/** A relative keystore path is taken from the repository root. */
fun keystoreOf(path: String): File {
    if (path == "~" || path.startsWith("~/")) {
        return File(System.getProperty("user.home") + path.removePrefix("~"))
    }
    return rootProject.file(path)
}

/** The four values of one signing key, read as `<property>storeFile`… or `<env>STORE_FILE`…. */
class SigningKey(
    val label: String,
    val storeFile: SigningValue,
    val storePassword: SigningValue,
    val keyAlias: SigningValue,
    val keyPassword: SigningValue,
) {
    val values = listOf(storeFile, storePassword, keyAlias, keyPassword)
    val keystore: File? = storeFile.value?.let { keystoreOf(it) }
    val given: Boolean get() = values.any { it.value != null }

    /** Fails naming every missing value, or the keystore path when no file is there. */
    fun check() {
        val missing = values.filter { it.value == null }
        if (missing.isNotEmpty()) {
            val lines = missing.joinToString("\n") { "  - ${it.property} (or env ${it.env})" }
            throw GradleException("$label signing values missing:\n$lines")
        }
        if (keystore != null && !keystore.isFile) {
            throw GradleException(
                "$label keystore not found: $keystore (from ${storeFile.property} or env ${storeFile.env})",
            )
        }
    }
}

fun signingKey(
    label: String,
    property: String,
    env: String,
): SigningKey =
    SigningKey(
        label,
        signingValue("${property}storeFile", "${env}STORE_FILE"),
        signingValue("${property}storePassword", "${env}STORE_PASSWORD"),
        signingValue("${property}keyAlias", "${env}KEY_ALIAS"),
        signingValue("${property}keyPassword", "${env}KEY_PASSWORD"),
    )

val releaseKey = signingKey("Release", "omniretro.", "OMNIRETRO_")

// Optional: without it, debug builds use the machine's default debug key.
val debugKey = signingKey("Debug", "omniretro.debug.", "OMNIRETRO_DEBUG_")

// A release has two APKs: this build makes the 64-bit one, or the 32-bit one with -Pomniretro.32bit.
val packagedAbis =
    if (providers.gradleProperty("omniretro.32bit").isPresent) {
        listOf("armeabi-v7a")
    } else {
        listOf("arm64-v8a", "x86_64")
    }

android {
    namespace = "dev.neolao.omniretro"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.neolao.omniretro"
        minSdk = 23
        targetSdk = 35
        versionCode = 15
        versionName = "0.14.0"
        ndk { abiFilters += packagedAbis }
    }

    // Lint gates only calls above minSdk; its other checks are not triaged.
    lint {
        checkOnly += "NewApi"
        error += "NewApi"
        abortOnError = true
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKey.keystore
            storePassword = releaseKey.storePassword.value
            keyAlias = releaseKey.keyAlias.value
            keyPassword = releaseKey.keyPassword.value
        }
        if (debugKey.given) {
            create("fixedDebug") {
                storeFile = debugKey.keystore
                storePassword = debugKey.storePassword.value
                keyAlias = debugKey.keyAlias.value
                keyPassword = debugKey.keyPassword.value
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            if (debugKey.given) {
                signingConfig = signingConfigs.getByName("fixedDebug")
            }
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
}

// Only signing needs the values: tests and lint run without them.
gradle.taskGraph.whenReady {
    if (hasTask(":app:packageRelease") || hasTask(":app:signReleaseBundle")) {
        releaseKey.check()
    }
    if (debugKey.given && hasTask(":app:packageDebug")) {
        debugKey.check()
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation(project(":libretrodroid"))

    testImplementation("junit:junit:4.13.2")
    // The JVM unit tests have only a stub of org.json; the app uses the one of Android.
    testImplementation("org.json:json:20260814")
}
