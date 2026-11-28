# OmniRetro

An Android retro-gaming frontend. Games run embedded through LibretroDroid or in an external emulator, with a gamepad overlay drawn on top of it.

<!-- vibe:begin:features -->
## Features

OmniRetro is a bare scaffold: it opens a screen showing its name. No game feature exists yet.
<!-- vibe:end:features -->

<!-- vibe:begin:install -->
## Installation

Prerequisites: JDK 17 and the Android SDK (platform 35).

1. Point Gradle to the SDK: `echo "sdk.dir=$ANDROID_HOME" > local.properties`
2. Build the debug APK: `./gradlew assembleDebug`
3. Find it in `app/build/outputs/apk/debug/`, then install it on a device with `adb install`.
<!-- vibe:end:install -->

<!-- vibe:begin:usage -->
## Usage

Open the installed app: it shows the name "OmniRetro".

For development:

- Run the tests: `./gradlew testDebugUnitTest`
- Check the code style: `./gradlew ktlintCheck`
<!-- vibe:end:usage -->

<!-- vibe:begin:docs-index -->
## Documentation

No additional documentation yet.
<!-- vibe:end:docs-index -->
