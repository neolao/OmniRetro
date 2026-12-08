# UI inventory — OmniRetro

> Written by `/ux:discover`, refreshed by `/ux:implement`. Describes the UI as it *is*, not as it should be.
> Paths below are relative to `app/src/main/kotlin/dev/neolao/omniretro/` unless they start with `app/` or `.ux/`.

## UI stack

- **Framework / UI layer:** Jetpack Compose (BOM 2024.10.01, `app/build.gradle.kts:153`) in three activities: `MainActivity` (library), `settings/SetupActivity` (setup), `game/GameActivity` (game, `:game` process). Manifest theme `@android:style/Theme.Material.NoActionBar` (`app/src/main/AndroidManifest.xml:15`).
- **Component library / design system:** Material 3 from the BOM, used as is; shared pieces in `ui/` (`OmniRetroTheme`, `GameCover`, `SystemName`).
- **Styling approach:** `MaterialTheme` defaults plus literal `Color(0x…)` and `.dp` values in composables; no custom typography or shapes.
- **UI state management:** Compose state (`remember`/`rememberSaveable`) fed by the application object and stores; no ViewModel.
- **Routing / navigation:** state-based, no NavHost: `enum Tab` in `home/LibraryScreen.kt:37-45,65`; save states/backups swapped in at `LibraryScreen.kt:76-85`; console screen `opened` state `settings/SettingsScreen.kt:38-43`; pause sub-screens sealed `PauseScreen` (`game/PauseNavigation.kt`, `game/PausePanel.kt:95-107`); setup `enum SetupStep` (`settings/SetupActivity.kt:31,46`); `BackHandler` on each sub-screen.
- **i18n:** Android string resources, snake_case keys, `app/src/main/res/values/strings.xml` (336 strings, English, no other locale); one hardcoded label `game/TouchEditScreen.kt:504`.
- **UI testing:** none (no `app/src/androidTest`); screens are checked on the emulator.

## Design tokens

| Token family | Source file | Values / scale |
|---|---|---|
| Colors | `ui/OmniRetroTheme.kt:12` | library defaults (`darkColorScheme()`); literals outside the theme in `game/TouchControls.kt:60-64`, `game/TouchEditScreen.kt:80-82`, `game/PausePanel.kt:50-54`, `game/GameActivity.kt:1047,1050`, `ui/GameCover.kt:35,39`; icon colors in `app/src/main/res/values/colors.xml` |
| Typography | none | library defaults; 64 `MaterialTheme.typography` uses (bodySmall 25, titleMedium 22, titleSmall 9, others ≤4); no `.sp` literal |
| Spacing | none | literals: 8 dp ×44, 16 dp ×41, 12 dp ×13, 4 dp ×7, then 2/6/24/64 dp |
| Radii / borders | none | library defaults; `RoundedCornerShape(12.dp)` written 3× (`game/PausePanel.kt:59`, `game/TouchEditScreen.kt:290`, `game/GameActivity.kt:1047`) |
| Breakpoints | none | no window-size classes; pause entries fixed `ENTRY_WIDTH = 280.dp` (`game/PausePanel.kt:55`) |
| Motion | none | one `AnimatedVisibility` (`home/Tabs.kt:79`) |
| Theming (dark mode…) | `ui/OmniRetroTheme.kt:12` | single dark theme, forced; ignores the system setting; no dynamic color |

## Screens / views

| Screen | Entry point (route / menu / panel) | Source | Purpose | Capture |
|---|---|---|---|---|
| Home tab | app launch, Home tab | `home/LibraryScreen.kt`, `home/Tabs.kt:42-75`, `home/GameCards.kt` | open a ROM file, Recent and Favorites rows | `.ux/captures/baseline/home.png`, `.ux/captures/baseline/home-landscape.png` |
| Systems tab — list | Systems tab | `home/Tabs.kt:95-122` | systems with game counts | `.ux/captures/baseline/systems.png` |
| Systems tab — a system's games | tap a system | `home/Tabs.kt:101-104,151`, `home/GameRows.kt:71` | games of one system | `.ux/captures/baseline/system-games.png` |
| Search tab | Search tab | `home/Tabs.kt:125-148` | find a game by title | `.ux/captures/baseline/search.png` |
| Settings tab | Settings tab | `settings/SettingsScreen.kt`, `settings/*Section.kt` | folders, resume, save write, orientation, fast forward, rewind, covers, consoles, ROM and BIOS folders, updates | `.ux/captures/baseline/settings-1.png`…`settings-5.png`, `.ux/captures/baseline/settings-landscape.png` |
| Console screen | Settings › Consoles › a console | `settings/ConsoleScreen.kt`, `settings/DisplaySection.kt`, `settings/CoreOptionsSection.kt`, `settings/TouchProfilesSection.kt` | per-console display, core options, touch profiles | `.ux/captures/baseline/console-screen.png`, `.ux/captures/baseline/console-screen-2.png` |
| Save states screen | long press a game › Save states | `home/SaveStatesScreen.kt` | view and delete states | none — needs a game with states |
| Save backups screen | long press a game › Restore previous save | `home/SaveBackupsScreen.kt` | restore an older save | none — needs backups |
| Setup (3 steps) | first launch, or Settings › Set up again | `settings/SetupActivity.kt` | ROM, save and BIOS folders | `.ux/captures/baseline/setup.png` |
| Pause menu | Back during a game | `game/PausePanel.kt:94-246` | resume, states, display, options, touch, restart, quit | `.ux/captures/baseline/pause-menu.png` |
| Pause › slot grid | Save to slot / Load slot | `game/PausePanel.kt:267-366` | pick a slot | `.ux/captures/baseline/pause-slots.png` |
| Pause › Display | Display | `game/PausePanel.kt:369-384`, `settings/DisplayControls.kt` | picture settings over the game | `.ux/captures/baseline/pause-display.png` |
| Pause › Game options | Game options | `game/GameOptionsScreen.kt` | per-game core options | none |
| Pause › Touch profiles | Touch profile: X | `game/ProfileDialog.kt` | choose/manage touch profiles | none |
| Touch controls editor | Pause › Touch controls | `game/TouchEditScreen.kt` | move and resize touch buttons | none |
| Save problem / error screen | automatic on a save or load error | `game/GameActivity.kt:1686-1718` | explain and choose what to do | none — error path |

## Reusable components

| Component | Source | Used for | States / variants supported |
|---|---|---|---|
| `OmniRetroTheme` | `ui/OmniRetroTheme.kt:11` | every activity | dark only |
| `GameCover` | `ui/GameCover.kt:28-55` | cards and rows | placeholder (initials on a hue), art loaded, art known missing |
| `FavoriteStar` | `home/GameRows.kt:31` | cards and rows | on, off |
| `GameRow` / `GameCardRow` | `home/GameRows.kt:71`, `home/GameCards.kt:25` | lists, Home rows | default; long press opens Game menu |
| `GameMenu` | `home/GameMenu.kt:34` | long press on a game | bottom sheet of entries |
| `ChoiceDialog` | `settings/OptionChoices.kt:17-37` | core options, game options | radio list, Cancel |
| `Choice` | `settings/DisplayControls.kt:121` | radio rows | selected, enabled/disabled |
| `DisplayControls` | `settings/DisplayControls.kt:46` | console screen, pause Display | enabled/disabled HD quality |

## Interaction patterns in use

- Settings change on tap, no Save button; switch rows are `toggleable` with an explanation line below (7 copies, e.g. `settings/ResumeSection.kt:30-43`).
- Destructive actions confirmed by `AlertDialog` in the library, by inline confirmation screens in the pause menu (`game/PausePanel.kt:326,387,405`).
- Long press on a game opens the Game menu; TalkBack gets it as a custom action (`home/GameRows.kt:53-67`).
- Gamepad: initial focus requested on pause, setup and dialogs (15 `requestFocus()` in 9 files); none on the library tabs or Settings.
- Errors: plain text, error-colored text or Toasts (`home/Tabs.kt:108,141,143`, `game/GameOptionsScreen.kt:78,81`, `settings/DisplaySection.kt:65`).

## Known gaps

- Literal colors outside the theme, scrim `0xE6101223` defined 3× (`game/PausePanel.kt:50,54`, `game/TouchEditScreen.kt:82`).
- No shared section header or settings row: the patterns are copied by hand (`settings/SettingsScreen.kt:50-98`, each `settings/*Section.kt`).
- Headers mixed: TopAppBar with back on Save states/backups (`home/SaveStatesScreen.kt:107`, `home/SaveBackupsScreen.kt:86`), bare headline without back on Settings/Console (`settings/SettingsScreen.kt:45`, `settings/ConsoleScreen.kt:25`), no header on a system's game list (`home/Tabs.kt:101-104`, `.ux/captures/baseline/system-games.png`).
- Row heights and tap areas differ: 16 dp (`home/Tabs.kt:114`), 12 dp (`settings/SettingsScreen.kt:79`), 8 dp (`home/SaveBackupsScreen.kt:140`), option rows only as wide as their text (`settings/CoreOptionsSection.kt:64`, `game/GameOptionsScreen.kt:69,89`).
- No visible focus indication for gamepad (no `onFocusChanged`/`indication` in the code).
- Dialog styles mixed: inline screens vs `AlertDialog` vs an AlertDialog used as a pause sub-screen (`game/PausePanel.kt:178`).
- Hardcoded percent label `game/TouchEditScreen.kt:504`.
- No light theme and no follow-system setting (`ui/OmniRetroTheme.kt:12`).
- Gamepad cannot reach the library tabs, Settings or the game menu; no focus indication (audit 2026-12-08 F1, F2, F4).
- Systems and Search tabs show empty messages during the first scan (`home/Tabs.kt:106-110,140-146`, audit F16).
- No design tokens yet — `.ux/style.md` is the reference until `/ux:implement` creates them.
