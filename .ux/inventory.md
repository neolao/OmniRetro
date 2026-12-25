# UI inventory — OmniRetro

> Written by `/ux:discover`, refreshed by `/ux:implement`. Describes the UI as it *is*, not as it should be.
> Paths below are relative to `app/src/main/kotlin/dev/neolao/omniretro/` unless they start with `app/` or `.ux/`.

## UI stack

- **Framework / UI layer:** Jetpack Compose (BOM 2024.10.01, `app/build.gradle.kts:153`) in three activities: `MainActivity` (library), `settings/SetupActivity` (setup), `game/GameActivity` (game, `:game` process). Manifest theme `@android:style/Theme.Material.NoActionBar` (`app/src/main/AndroidManifest.xml:15`).
- **Component library / design system:** Material 3 themed by the "Console" style (`.ux/style.md`, ADR `.vibe/decisions/022-app-theme-tokens-and-focus.md`); shared pieces in `ui/` (`OmniRetroTheme`, `Palette`, `FocusRing`, `ScreenHeader`, `SettingsGroup`, `Rows`, `AppButton`, `StatusLine`, `SystemBars`, `ContentWidth`, `GameCover`, `SystemName`, `SliderRow`, `Busy`).
- **Styling approach:** theme tokens from `ui/Palette.kt` and `ui/OmniRetroTheme.kt` (colours, Lexend type scale, shapes); in-game touch buttons keep their own literals (`game/TouchControls.kt:60-64`).
- **UI state management:** Compose state (`remember`/`rememberSaveable`) fed by the application object and stores; no ViewModel.
- **Routing / navigation:** state-based, no NavHost: `enum Tab` in `home/LibraryScreen.kt:37-45,65`; save states/backups swapped in at `LibraryScreen.kt:76-85`; console screen `opened` state `settings/SettingsScreen.kt:38-43`; pause sub-screens sealed `PauseScreen` (`game/PauseNavigation.kt`, `game/PausePanel.kt:95-107`); setup `enum SetupStep` (`settings/SetupActivity.kt:31,46`); `BackHandler` on each sub-screen.
- **i18n:** Android string resources, snake_case keys, `app/src/main/res/values/strings.xml` (384 strings, English, no other locale); one hardcoded label `game/TouchEditScreen.kt:491`.
- **UI testing:** none (no `app/src/androidTest`); screens are checked on the emulator.

## Design tokens

| Token family | Source file | Values / scale |
|---|---|---|
| Colors | `ui/Palette.kt` | light and dark palettes (`.ux/style.md` Palette table); touch button literals in `game/TouchControls.kt:60-64`; icon colors in `app/src/main/res/values/colors.xml` |
| Typography | `ui/OmniRetroTheme.kt` | Lexend (bundled, `res/font/`), scale 32/22/18/16/14/12 sp |
| Spacing | none (style.md scale 4/8/12/16/24/32/48) | literals per composable; shared `ROW_MIN_HEIGHT`, `MIN_TOUCH_TARGET`, `FOCUS_RING_ROOM` (`ui/Rows.kt`, `ui/FocusRing.kt`) |
| Radii / borders | `ui/OmniRetroTheme.kt` | shapes 12/16/24 dp; `outline` (≥ 3:1) for controls, `border` (decorative) on outlineVariant |
| Breakpoints | `ui/ContentWidth.kt` | `WIDE_WINDOW_DP = 600` (rail vs bottom bar, pause columns); reading width 600 dp; card widths `home/LibraryNavigation.kt` |
| Motion | `ui/FocusRing.kt` | focus scale 1.04 in 120 ms, off when animations are off; one `AnimatedVisibility` (`home/Tabs.kt`) |
| Theming (dark mode…) | `settings/ThemeChoice.kt`, `ui/OmniRetroTheme.kt` | Light / Dark / Automatic setting (Automatic follows the phone); game process always dark; no dynamic color |

## Screens / views

| Screen | Entry point (route / menu / panel) | Source | Purpose | Capture |
|---|---|---|---|---|
| Home tab | app launch, Home tab | `home/LibraryScreen.kt`, `home/Tabs.kt:42-75`, `home/GameCards.kt` | open a ROM file, Recent and Favorites rows | `.ux/captures/baseline/home.png`, `.ux/captures/baseline/home-landscape.png` |
| Systems tab — list | Systems tab | `home/Tabs.kt:95-122` | systems with game counts | `.ux/captures/baseline/systems.png` |
| Systems tab — a system's games | tap a system | `home/Tabs.kt:101-104,151`, `home/GameRows.kt:71` | games of one system | `.ux/captures/baseline/system-games.png` |
| Search tab | Search tab | `home/Tabs.kt:125-148` | find a game by title | `.ux/captures/baseline/search.png` |
| Cover search | game menu > Search for a cover | `home/CoverSearchScreen.kt` | suggested name to edit, Search, covers found in a grid (waiting, loaded, unavailable), searching, no result, problem | — |
| Settings tab | Settings tab | `settings/SettingsScreen.kt`, `settings/*Section.kt` | folders, resume, save write, orientation, fast forward, rewind, covers (with the ScreenScraper choice, its account dialog, the search of missing covers with its progress and Stop, a status line and a deletion row), consoles, ROM and BIOS folders, updates | `.ux/captures/baseline/settings-1.png`…`settings-5.png`, `.ux/captures/baseline/settings-landscape.png` |
| BIOS files | Settings › BIOS files | `settings/BiosScreen.kt` | one card per console, each file with its status; checking, found, missing (optional or required), wrong version, not prepared | — |
| Console screen | Settings › Consoles › a console | `settings/ConsoleScreen.kt`, `settings/DisplaySection.kt`, `settings/CoreOptionsSection.kt`, `settings/TouchProfilesSection.kt` | per-console display, core options, touch profiles | `.ux/captures/baseline/console-screen.png`, `.ux/captures/baseline/console-screen-2.png` |
| Save states screen | long press a game › Save states | `home/SaveStatesScreen.kt` | view and delete states | none — needs a game with states |
| Save backups screen | long press a game › Restore previous save | `home/SaveBackupsScreen.kt` | restore an older save | none — needs backups |
| Setup (3 steps) | first launch, or Settings › Set up again | `settings/SetupActivity.kt` | ROM, save and BIOS folders | `.ux/captures/baseline/setup.png` |
| Pause menu | Back during a game | `game/PausePanel.kt:94-246` | resume, states, display, options, touch, restart, quit | `.ux/captures/baseline/pause-menu.png` |
| Pause › slot grid | Save to slot / Load slot | `game/PausePanel.kt:267-366` | pick a slot | `.ux/captures/baseline/pause-slots.png` |
| Pause › Display | Display | `game/PausePanel.kt:548`, `settings/DisplayControls.kt` | picture settings over the game | `.ux/captures/baseline/pause-display.png` |
| Pause › Game options | Game options | `game/GameOptionsScreen.kt` | per-game core options and display overrides (side bands included) | none |
| Pause › Touch profiles | Touch profile: X | `game/ProfileDialog.kt` | choose/manage touch profiles | none |
| Touch controls editor | Pause › Touch controls | `game/TouchEditScreen.kt` | select, move (drag, arrows, TalkBack actions) and resize touch buttons | none |
| Save problem / error screen | automatic on a save or load error | `game/GameActivity.kt:2002` | explain and choose what to do | none — error path |

## Reusable components

| Component | Source | Used for | States / variants supported |
|---|---|---|---|
| `OmniRetroTheme` | `ui/OmniRetroTheme.kt:11` | every activity | dark only |
| `GameCover` | `ui/GameCover.kt:28-55` | cards and rows | placeholder (initials on a hue), art loaded, art known missing, kept cover (the player's or fetched from ScreenScraper) |
| `FavoriteStar` | `home/GameRows.kt:31` | cards and rows | on, off |
| `GameRow` / `GameCardRow` | `home/GameRows.kt:71`, `home/GameCards.kt:25` | lists, Home rows | default; long press opens Game menu |
| `GameMenu` | `home/GameMenu.kt:34` | long press on a game | bottom sheet of entries |
| `ChoiceDialog` | `settings/OptionChoices.kt:24` | core options, game options | radio list, Cancel |
| `ChoiceRow` | `settings/OptionChoices.kt:61` | picture filter, HD quality, aspect ratio, picture position (console Display, pause Display), Nintendo DS screens (console Display), theme, orientation, save writing, rewind and fast forward (Settings) | current value at the end of the row, or under the title for long values (`valueBelow`), opens `ChoiceDialog`; enabled/disabled |
| `Choice` | `settings/DisplayControls.kt:243` | radio rows | selected |
| `DisplayControls` | `settings/DisplayControls.kt:60` | console screen, pause Display | enabled/disabled HD quality, band width slider shown while side bands are on |
| `AppButton`, `ListRow` | `ui/AppButton.kt`, `ui/Rows.kt` | every button and list row | title on up to two lines, enabled, disabled (dimmed), a row without action only informs, busy (spinner, taps ignored, focus kept, announced "In progress") |
| `BusyDialog` | `ui/Busy.kt` | copy of saves, config export and read | cannot be dismissed |
| `ConfigUnreachableGroup` | `settings/ConfigUnreachableGroup.kt` | console screen without the config folder | error line under the group title |
| `SliderRow` | `ui/SliderRow.kt` | touch editor size and opacity, side band width (console Display, pause Display, game options dialog) | enabled/disabled, stepped or continuous; says its name and value to TalkBack |

## Interaction patterns in use

- Settings change on tap, no Save button; switch rows are `toggleable` with an explanation line below (7 copies, e.g. `settings/ResumeSection.kt:30-43`).
- Destructive actions confirmed by `AlertDialog` in the library, by inline confirmation screens in the pause menu (`game/PausePanel.kt:326,387,405`).
- Long press on a game opens the Game menu; TalkBack gets it as a custom action (`home/GameRows.kt:53-67`).
- Gamepad and TV remote: every screen asks for a start focus (`ui/StartFocus.kt`), Search excepted; holding OK on a game opens its menu (item 019).
- Errors: plain text, error-colored text or Toasts (`home/Tabs.kt:108,141,143`, `game/GameOptionsScreen.kt:150,157`, `settings/DisplaySection.kt:51`).

## Known gaps

- Closed by item 056 (2026-12-08): literal overlay colours, hand-copied headers/rows, mixed row heights, missing focus indication, no light theme, gamepad unable to reach tabs/Settings/game menu.
- Hardcoded percent label `game/TouchEditScreen.kt` (backlog 058).
- Closed by item 057 (2026-12-23): empty messages during the first scan (F16), core options and display hidden without the config folder (F17), no busy state on a restore, the pause entries, Rescan and config import/export (F18, F29), no Retry on a failed save copy (F30).
- Closed by item 059 (2026-12-23): touch controls moved by dragging only (F19), sliders without a name or value for TalkBack (F22).
- Confirmations still drawn two ways: inline pages in the pause panel vs `AlertDialog` in the library (audit F15), now both themed.
