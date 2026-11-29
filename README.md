# OmniRetro

An Android retro-gaming frontend. Games run embedded through LibretroDroid or in an external emulator, with a gamepad overlay drawn on top of it.

<!-- vibe:begin:features -->
## Features

- Open a Game Boy Advance game (`.gba`, or a `.zip` holding one) from your phone's files and play it, with sound.
- Play with a connected gamepad (default button mapping).
- Your in-game saves are kept: they are written each time you leave the game screen, named after the game file (`<game>.srm`, as RetroArch does), and never replaced by a half-written file.
- If a save cannot be read or written, a message names the game and lets you decide (play without saving, retry, or quit).
- A file OmniRetro cannot play is refused with a message naming it; a damaged game shows an error screen instead of crashing.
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

1. Open OmniRetro and tap **Open ROM**.
2. Pick a `.gba` file, or a `.zip` holding one: the game starts.
3. Press Back to leave the game: its in-game save is written first.

For development:

- Run the tests: `./gradlew testDebugUnitTest`
- Check the code style: `./gradlew ktlintCheck`
<!-- vibe:end:usage -->

<!-- vibe:begin:docs-index -->
## Documentation

No additional documentation yet.
<!-- vibe:end:docs-index -->
