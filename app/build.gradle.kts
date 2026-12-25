import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

class NamedValue(
    val property: String,
    val env: String,
    val value: String?,
)

fun namedValue(
    property: String,
    env: String,
): NamedValue {
    val fromProperty = providers.gradleProperty(property).filter { it.isNotBlank() }
    val fromEnvironment = providers.environmentVariable(env).filter { it.isNotBlank() }
    return NamedValue(property, env, fromProperty.orElse(fromEnvironment).orNull)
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
    val storeFile: NamedValue,
    val storePassword: NamedValue,
    val keyAlias: NamedValue,
    val keyPassword: NamedValue,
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
        namedValue("${property}storeFile", "${env}STORE_FILE"),
        namedValue("${property}storePassword", "${env}STORE_PASSWORD"),
        namedValue("${property}keyAlias", "${env}KEY_ALIAS"),
        namedValue("${property}keyPassword", "${env}KEY_PASSWORD"),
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

// The Google client of the drive flavor (README, "Google Drive build"); without it that build says it cannot sign in.
val driveClientId = namedValue("omniretro.drive.clientId", "OMNIRETRO_DRIVE_CLIENT_ID").value.orEmpty()
val driveClientSecret = namedValue("omniretro.drive.clientSecret", "OMNIRETRO_DRIVE_CLIENT_SECRET").value.orEmpty()

// The developer access of ScreenScraper, built into the APK (ADR 053); without it the app does not offer ScreenScraper.
val screenScraperDevId = namedValue("omniretro.screenscraper.devId", "OMNIRETRO_SCREENSCRAPER_DEV_ID")
val screenScraperDevPassword =
    namedValue("omniretro.screenscraper.devPassword", "OMNIRETRO_SCREENSCRAPER_DEV_PASSWORD")
if ((screenScraperDevId.value == null) != (screenScraperDevPassword.value == null)) {
    throw GradleException(
        "ScreenScraper needs both ${screenScraperDevId.env} and ${screenScraperDevPassword.env}, or neither",
    )
}

/** In Base64, so that no character of the value is read as resource syntax. */
fun base64Resource(value: NamedValue): String {
    val text = value.value.orEmpty().trim()
    return Base64.getEncoder().encodeToString(text.toByteArray())
}

android {
    namespace = "dev.neolao.omniretro"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.neolao.omniretro"
        minSdk = 23
        targetSdk = 35
        versionCode = 20
        versionName = "0.19.0"
        ndk { abiFilters += packagedAbis }
        resValue("string", "screenscraper_dev_id", base64Resource(screenScraperDevId))
        resValue("string", "screenscraper_dev_password", base64Resource(screenScraperDevPassword))
    }

    // Google Drive sync exists only in the drive flavor (ADR 044): standard, the one released, holds none of its code.
    flavorDimensions += "sync"
    productFlavors {
        create("standard") {
            dimension = "sync"
            isDefault = true
        }
        create("drive") {
            dimension = "sync"
            resValue("string", "drive_client_id", driveClientId)
            resValue("string", "drive_client_secret", driveClientSecret)
        }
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
    val flavors = listOf("Standard", "Drive")
    if (flavors.any { hasTask(":app:package${it}Release") || hasTask(":app:sign${it}ReleaseBundle") }) {
        releaseKey.check()
    }
    if (debugKey.given && flavors.any { hasTask(":app:package${it}Debug") }) {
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
