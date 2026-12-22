# Product — OmniRetro

> Written by `/ux:discover`. Edit freely — re-run `/ux:discover` to refresh.
> Add `<!-- keep -->` on a section heading to preserve it on refresh.

## What it is

OmniRetro is an Android retro-gaming frontend: it lists the games found in the player's own ROM folders and plays Game Boy Advance, NES, Super Nintendo, Game Boy, Game Boy Color, Mega Drive, Master System and Game Gear games with bundled emulators, with touch controls or a gamepad, save states, rewind and fast forward. Saves can live in a folder shared with a RetroArch-based handheld through Syncthing (README.md:3,8-30).

## Platform & surface

- **Platform:** mobile (Android, Jetpack Compose, minSdk 23), one `app` module.
- **Devices & input:** phone (touch, portrait and landscape; reference 1080x2400 emulator), Android gaming handheld (built-in gamepad, small screen, mostly landscape), tablet, and TV (Android TV remote, backlog 019). Touch and gamepad both drive the whole app (Product Owner, item 056). Smallest width: a phone in portrait, about 360 dp (not stated in code; assumption).
- **Runs with:** `source ~/toolchain/env.sh && ./gradlew assembleStandardDebug`, then `adb install -r app/build/outputs/apk/standard/debug/app-standard-debug.apk` on `emulator-5554` (package `dev.neolao.omniretro.debug`).

## Users

| Role | Expertise | Frequency of use | Context of use | Main goal |
|---|---|---|---|---|
| Retro player | expert: keeps their own ROM, BIOS and save folders, syncs saves with Syncthing | daily | short sessions on a phone or a handheld, often holding a gamepad; sometimes on a TV | get into a game fast and pick it up where they left off |

## Jobs to be done

1. When they have a few minutes, the retro player wants to start a recent or favorite game in one or two actions, so that they play right away.
2. When they look for a specific game, the retro player wants to find it by system or by name, so that they do not scroll a long list.
3. When they install the app or add a device, the retro player wants to point it at their ROM, save and BIOS folders once, so that their library and saves follow them.
4. When they are in a game, the retro player wants to pause, save or load a state, change the display or the touch layout, and resume, so that they never lose progress.
5. When something is off (a console's picture, a core option, a gamepad button), the retro player wants to adjust it per console, so that each system plays as they like.

## Constraints

- **Brand / design system:** none yet beyond Material 3 defaults; the launcher icon is a white gamepad on a violet-blue gradient (`#6A3DE8` → `#3358D4`, `app/src/main/res/values/colors.xml`). The visual direction is chosen in item 056.
- **Accessibility target:** Android guidelines: touch targets at least 48 dp, text contrast WCAG 2.2 AA, text follows the system font size (Product Owner, 2026-12-08).
- **Localization:** English only today (`res/values/strings.xml`); French planned (backlog 037), so labels must survive about 30 % text expansion.
- **Performance / offline / other:** fully offline except cover downloads and the update check; the pause menu and touch editor draw over a running emulator picture and always stay dark; Light / Dark / Automatic theme setting, Automatic by default (Product Owner, item 056).

## Vocabulary

Glossary: `.vibe/glossary.md`. Terms used in the UI: ROM, ROM folder, Save folder, BIOS, BIOS folder, System (console), Library, Favorite, Recent games, Cover, Setup, Touch controls, Custom touch layout (touch profile), Save state, Slot, Quick save, Game menu, Pause panel, Display settings, Picture filter, HD mode, Aspect ratio, Integer scaling, Core options, Fast forward, Rewind.
