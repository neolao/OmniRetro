# Ubiquitous Language

## ROM
A game file (`.gba`, `.nes`, `.sfc`/`.smc`, `.gb`, `.gbc`, `.md`/`.gen`/`.smd`, `.sms`, `.gg`, `.nds`, `.a26`, `.a78`, `.lnx`/`.lyx`, `.z64`/`.n64`/`.v64`, the PSP `.iso`/`.cso`/`.pbp`, a `.bin` under a Mega Drive, Atari 2600 or Atari 7800 folder, a `.chd`, `.cue` or `.m3u` disc game under a PlayStation, Sega CD or PC Engine CD folder (a `.pbp` under a PlayStation folder), a `.zip` holding one, or an arcade romset zip), picked by the user or found in a ROM folder. It is copied into the app's cache before a core runs it, except a bare disc image (a `.chd`, a PSP `.iso` or `.cso`), read in place.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeLaunch.kt`_

## Core
An emulator for one system, bundled in the app as a native library and run embedded through LibretroDroid. Each console has a default core, and the Game Boy and Game Boy Color offer a second one, chosen per console in its Emulator row (ADR 051); arcade games, which no extension places, run on FinalBurn Neo.
**Do not confuse with:** an external emulator (a separate app, ADR 040).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/SystemCores.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Save (in-game save, save RAM)
The battery-backed memory a game writes itself, stored as `<system>/<game name>.srm` in the save folder, named after the file the user opened (the zip's name for a zip), as RetroArch does. OmniRetro reads it fresh before the game starts and writes it whenever the game screen is left.
**Do not confuse with:** a save state (a snapshot of the whole emulator).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/save/SaveName.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`_

## Save folder
Where saves are kept: the folder the user picked in Settings (for example one synced by Syncthing with a handheld), or the app's private storage until one is chosen. Saves sit in one subfolder per system. A chosen folder that cannot be reached is reported, never silently replaced by app storage.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveRoot.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/SaveFolderChoice.kt`_

## System
The kind of console a game is for, named like the ROM folders of RetroArch-based handhelds (`gba`, `nes`, `snes`, `gb`, `gbc`, `md`, `sms`, `gg`, `nds`, `atari2600`, `atari7800`, `lynx`, `pce`, `ngp`, `ngc`, `ws`, `wsc`, `psx`, `segacd`, `pcecd`, `arcade`). It is decided by the file extension, for an ambiguous `.bin` or `.chd` by the folder hint, and for Arcade, which has no extension, by the library scan (ADR 033); a game listed by the library launches under the system the scan stored. It names the save subfolder; Settings lists each one with its own screen (the English interface says "system", the French one "console") (display, core options, default touch profile). Each per-system fact lives in one table row, and a test fails when a known system lacks a row (ADR 020); facts only some systems have (button labels, controller type, core option defaults) live in sparse tables whose keys must be known systems (ADR 021).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/FolderHint.kt`, `app/src/main/kotlin/dev/neolao/omniretro/ui/SystemName.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/Console.kt`, `app/src/test/kotlin/dev/neolao/omniretro/rom/KnownSystemsTest.kt`_

## Set-aside save
The progress of a play session kept in the app when the same game's save was changed on another device meanwhile: the other device's save is kept, the session's bytes go to a file of their own, never overwritten.
**Do not confuse with:** a Syncthing conflict copy (`*.sync-conflict-*`), made by Syncthing and ignored by OmniRetro.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`_

## ROM folder
A folder the user added in Settings so its games, subfolders included, appear in the library. OmniRetro only reads it; removing it from the list never deletes its files. One ROM folder may not contain another.
**Do not confuse with:** the save folder (where saves are written).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/settings/RomFolderChoice.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/RomFolders.kt`_

## Library
The games found in the ROM folders, one per file, browsed from the home screen: recent games and favorites on Home, games grouped by system, and a search by title words; each game shows its cover, its title and its favorite star. It is rebuilt by a scan each time the home screen comes back; a file unchanged in size and date is not read again. During a scan, games appear as they are confirmed and Home, Systems, Search and the Rescan button show how many were found; a vanished file leaves the list only when the scan ends.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/library/Library.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/Browse.kt`, `app/src/main/kotlin/dev/neolao/omniretro/home/Tabs.kt`_

## Favorite
A game the player starred from any card or row of the library; Home lists the favorites by title. A favorite belongs to the game's system and content, not to its file, so a moved or renamed file stays starred and two copies share the star; it is kept on the phone, apart from the rebuildable library, and stays even while the file is absent.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/library/GameRecords.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/Browse.kt`, `app/src/main/kotlin/dev/neolao/omniretro/home/GameRows.kt`_

## Recent games (launch history)
The games last launched from the library, newest first, each once; a launch counts once the game is prepared. Home shows the ten latest that are still in the library; the history keeps fifty, by system and content like favorites.
**Do not confuse with:** the autosave (where a game was left, not when it was launched).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/library/GameRecords.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/Browse.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Cover (box art)
The picture of a game's box, found by its libretro title in the libretro-thumbnails collection of its system and downloaded unless "Download covers" is off in Settings. Until it arrives, or when there is none, a placeholder shows the title's initials on a colour of its own. When libretro has none and ScreenScraper is set to Automatic in Settings or the player starts a search, a cover found there by the game's content (ADR 052, 053) fills in, kept on the device until the player deletes the ScreenScraper covers. A custom cover, a picture the player chose for the game, replaces them everywhere until it is removed.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/cover/Cover.kt`, `app/src/main/kotlin/dev/neolao/omniretro/cover/KeptCovers.kt`, `app/src/main/kotlin/dev/neolao/omniretro/cover/CoverFetcher.kt`, `app/src/main/kotlin/dev/neolao/omniretro/ui/GameCover.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/CoversSection.kt`_

## Game database
The list of known games of a system with their CRC and their libretro name, bundled with the app and generated from libretro-database (CC BY-SA 4.0). A game whose CRC is not in it is shown by its file name. Arcade titles come instead from the arcade list, generated from FinalBurn Neo's arcade dat and keyed by the CRC of the romset name, whose extra columns give each game's parent, BIOS, picture size and orientation.
**Do not confuse with:** Arcade game (keyed by romset name, not by content).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/library/GameDatabase.kt`, `tools/gamedb/generate.py`, `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeList.kt`, `tools/gamedb/generate_arcade.py`_


## Setup
The two-step guide that asks for the ROM folders, then the save folder, each with an explanation and a way to skip. It opens on each fresh app launch while no ROM folder is set, and from Settings with "Set up again".
**Do not confuse with:** Settings (where the same folders are changed at any time).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/settings/SetupActivity.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/Setup.kt`_

## Touch controls
The virtual gamepad drawn on the game screen when no physical gamepad is connected: the buttons of the game's system (D-pad, A, B, L, R, Start and Select for a Game Boy Advance; no L and R for NES, Game Boy and Game Boy Color; X and Y added as a diamond for a Super Nintendo; A, B and C in a row beside the D-pad and Start for a Mega Drive and a Sega CD; ✕, ○, □, △, L1, R1, L2, R2 (two shoulder rows), Start and Select for a PlayStation; 1, 2 and Start for a Master System and a Game Gear; Fire, the two difficulty switches Diff A and Diff B, Reset and Select for an Atari 2600; 1, 2, Pause and Select for an Atari 7800; A, B, Option 1, Option 2 and Pause for an Atari Lynx; six buttons 1 to 6, Coin and Start for Arcade, a button the game does not use hidden; A, B, Z, L, R, Start, an analog stick and a C-button cross, which pushes the right stick, for a Nintendo 64; ✕, ○, □, △, L, R, Start, Select and an analog stick for a PSP; a PlayStation also has two analog sticks), each button showing, and announced by, the name it has on that console, placed beside the game picture (below it in portrait, on its sides in landscape). They hide as soon as a gamepad connects; each press can vibrate the phone, unless "Vibrate on touch" is off in Settings. The player can move and resize each one and set their opacity from the pause menu (a custom layout, kept per system and orientation, and per screen layout on the Nintendo DS).
**Do not confuse with:** a gamepad (a physical controller, whose presence hides the touch controls).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/touch/ScreenSplit.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/TouchControls.kt`, `app/src/main/kotlin/dev/neolao/omniretro/touch/Gamepads.kt`, `app/src/main/kotlin/dev/neolao/omniretro/touch/CustomLayout.kt`, `app/src/main/kotlin/dev/neolao/omniretro/touch/TouchPad.kt`, `app/src/main/kotlin/dev/neolao/omniretro/touch/ButtonLabels.kt`, `app/src/main/kotlin/dev/neolao/omniretro/touch/ArcadeButtons.kt`_

## Custom touch layout
The player's own placement of the touch controls for one system and one orientation (and, on the Nintendo DS, one screen layout, ADR 047), made in the pause menu's Touch controls editor: where each control sits and how big it is (half to double its default size), saved on the phone. While a control is dragged, snapping to guides (on each time the editor opens; "Snap to guides" in English, "Aligner sur les repères" in French) snaps it into line with the other controls and the edges and middle of the touch area, with guide lines; the Size slider snaps to 100% and to same-shape controls. Reset brings back the default layout; the opacity belongs to the touch profile (each profile keeps its own; one without falls back to the opacity saved before profiles had their own, ADR 029).
**Do not confuse with:** the default layout, computed from the screen size, which is used until the player saves a custom one.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/touch/CustomLayout.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/TouchEditor.kt`, `app/src/main/kotlin/dev/neolao/omniretro/touch/Snap.kt`_

## Touch stick
An on-screen analog stick of the touch controls (Nintendo 64, PSP, and both sticks of a PlayStation): it centres where the thumb lands, pushes harder the farther the thumb moves from there, up to the edge of its ring, and keeps that finger wherever it goes until it lifts, so a thumb sliding off it never presses a nearby button.
**Do not confuse with:** the C-button cross of the Nintendo 64, which pushes the right stick all the way in fixed directions.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/touch/Sticks.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/TouchControls.kt`_

## Save state
A snapshot of the whole emulator at one moment, with a screenshot and the time it was taken, kept as one file next to the game's save in the save folder so it syncs too. A game has four numbered slots, a quick slot and an autosave. A state that cannot be read is reported as unreadable, and one made by another core of the console as from that emulator, by name; neither is loaded nor shown as empty. The player can delete one from the game menu's Save states screen; the save is never deleted.
**Do not confuse with:** the save (save RAM), which the game writes itself.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/state/StateFile.kt`, `app/src/main/kotlin/dev/neolao/omniretro/state/StateStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameStates.kt`_

## Game menu
The menu a long press on a game opens in the library (also the Y button of a gamepad or the MENU key of a remote on the selected game): play it, add it to or remove it from the favorites, or open its Save states screen to see and delete its states. Later items add a home shortcut and a reset of the game's own settings to it.
**Do not confuse with:** the pause panel, the in-game menu opened by Back while playing.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/home/GameMenu.kt`, `app/src/main/kotlin/dev/neolao/omniretro/home/LibraryNavigation.kt`, `app/src/main/kotlin/dev/neolao/omniretro/home/SaveStatesScreen.kt`_

## Slot
One of the four numbered places of a game where the player saves or loads a state from the pause panel. Saving over a slot that holds a file, even an unreadable one, and loading a slot both ask for confirmation.
**Do not confuse with:** the quick slot, saved and loaded without confirmation.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/state/StateStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/PauseNavigation.kt`_

## Autosave
The save state written each time the game screen is left, right after the save, when "Resume where I left off" is on. Reopening the game resumes from it; if the save changed since (for example on another device), the player chooses which progress to play.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/state/StateStore.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameStates.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Pause panel
What Back (or a gamepad's pause combination) opens during a game: the emulation stops and the panel shows the game's title over grouped buttons: Resume; fast forward, quick save, quick load, save to slot, load slot; display, game options, touch controls (and the touch profile when there are profiles); restart and quit. The groups sit side by side on a landscape or wide screen and stack otherwise, and the panel is always dark, whatever the theme. Restart asks for confirmation and starts the game over from the beginning, keeping the in-game save. While an action runs, its entry shows a spinner and the ones that need the emulator at rest are greyed out.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/game/PausePanel.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/PauseMenu.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/PauseNavigation.kt`_

## Pause combination
Two gamepad buttons held together that open the pause panel, from any gamepad, in addition to the Pause button: Select + Start unless changed in the system's Gamepad screen, kept per system and gamepad model; the order of the two buttons does not matter. Its buttons may also be game buttons, but no shortcut (fast forward, rewind, DS screen) may share one, Pause excepted: setting the combination clears such a shortcut and keeps every other button. Called the pause chord in code.
**Do not confuse with:** the Pause button (a single input, the Pause role of the gamepad mapping).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/gamepad/PadMapping.kt`, `app/src/main/kotlin/dev/neolao/omniretro/gamepad/ChordCapture.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/PauseChordDetector.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/ChordCaptureDialog.kt`_

## Multitap (adapter)
The accessory that plugs players 3 and 4 into a console: the Multitap on Super Nintendo and PlayStation, the Team Player or the 4-Way Play on Mega Drive and Sega CD. The player picks it per game ("Players 3 and 4"), none by default, because it can take player 2 away from a game for two.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/options/Multitap.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/ControllerTypes.kt`_

## Player (player port)
The player a connected gamepad plays as: its rank among the connected gamepads (by controller number), so the remaining gamepad becomes player 1 when the first one leaves. A handheld console has 1 player, a home console 2 or 4 depending on what it can plug (ADR 050); a gamepad beyond them plays nobody. Each player gets the console's controller (6-button pad on Mega Drive, DualShock on PlayStation), and a player's gamepad disconnecting during a game pauses it. Called the port in code (player 1 = port 0).
**Do not confuse with:** the controller number Android gives a gamepad, which does not shift when another gamepad leaves.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/game/PlayerPads.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/ControllerTypes.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Display settings
How a system's games are drawn: a picture filter, an HD mode with its quality, an aspect ratio, integer scaling and side bands. They belong to a system (a game can override them) and are the same value in Settings and in the pause panel; changing them while paused redraws the frozen picture without advancing the game. Until the user chooses, a television system shows 4:3 and a handheld its original shape.
**Do not confuse with:** Core options (the core's own settings).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/Settings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Side bands
In landscape with the touch controls shown, a band of the same width on each side of the game screen (5 to 30 % of its width, 15 % at first) that the picture stays out of; the picture keeps its shape between them. A display setting, off by default, per system with a per-game override; the bands never move the touch controls, which may still cover the picture, and are ignored in portrait or with a gamepad.
**Do not confuse with:** the touch controls' own room beside the picture in the touch split.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/PictureRect.kt`, `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/DisplayControls.kt`_

## Picture position
Where the game picture sits vertically in the room it has: Centred (the default), Top or Bottom. A display setting per system with a per-game override; it works in both orientations and with a gamepad, never changes the picture's size or shape, and never moves the touch controls. In landscape with the touch controls shown, Top and Bottom use the full height of the screen; in portrait it is the area above the controls.
**Do not confuse with:** side bands, which narrow the room on the left and right.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/PictureRect.kt`, `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/DisplayControls.kt`_

## Picture filter
The look applied to the game picture: Auto (LCD on a handheld, CRT on a television), Sharp, Smooth, LCD or CRT. Auto is the default; while HD mode is on, the filter is replaced.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/display/Shader.kt`_

## HD mode
An upscaling of the picture that replaces the filter, with a Low, Medium (default) or High quality; a device without GLES 3 plays Low and says so, while the stored quality is kept.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/Shader.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/DisplayControls.kt`_

## Aspect ratio
The shape the game picture takes on screen: Original (the game's own shape, 3:2 for the Game Boy Advance, the default), 4:3 (3:4 for a game taller than wide, such as a vertical arcade game), 16:9, or Stretch, which fills the room the touch controls leave (the whole screen with a gamepad).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/display/PictureRect.kt`_

## Integer scaling
Drawing each game pixel as a whole number of screen pixels: the picture's width in portrait, or its height in landscape, is the largest whole multiple of the game's size that fits, the other side follows the aspect ratio, and the picture is centred; off by default.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/PictureRect.kt`_

## Update check
The released app looks for a newer final release of OmniRetro on the public GitHub releases: at launch at most once a day while the "Check for updates" setting is on, and at once from the Settings button. A found update is remembered and offered again at each launch until it is installed; the APK is downloaded, then handed to the Android installer. Debug builds never check.
**Do not confuse with:** Rescan (looks for games in the ROM folders, not for a new app version).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/update/UpdateFlow.kt`, `app/src/main/kotlin/dev/neolao/omniretro/home/UpdateModel.kt`_

## BIOS
An original system file some cores need or can use (`gba_bios.bin`, `gb_bios.bin`, `gbc_bios.bin`, `bios_MD.bin`, `bios_E.sms`, `bios_U.sms`, `bios_J.sms`, `bios.gg`, `bios7.bin`, `bios9.bin`, `firmware.bin`, `7800 BIOS (U).rom`, `7800 BIOS (E).rom`, `lynxboot.img`, `scph101.bin`, `scph7001.bin`, `scph5501.bin`, `scph1001.bin`, all optional, the Sega CD region BIOS `bios_CD_U.bin`, `bios_CD_E.bin`, `bios_CD_J.bin`, the PC Engine CD `syscard3.pce`, and `neogeo.zip`, the Neo Geo BIOS that Neo Geo arcade games require). It is recognized by its size and CRC, one of the versions the catalog accepts, whatever its name (the Nintendo DS `firmware.bin`, which holds per-console settings, by its name and size; `neogeo.zip`, which differs between versions, by its name only), in the BIOS folder or in a ROM folder, and is then copied into the core's system directory; a BIOS in a ROM folder is never listed as a game. For Mega Drive, Sega CD, Master System and Game Gear the app turns the core's BIOS option on by default, since the core would otherwise ignore it. A file with the expected name but other content is "not the right version".
**Do not confuse with:** System (the kind of console); the libretro system directory is where BIOS copies go, not a System.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/bios/BiosCatalog.kt`, `app/src/main/kotlin/dev/neolao/omniretro/bios/BiosMatch.kt`, `app/src/main/kotlin/dev/neolao/omniretro/bios/SystemDirectory.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/Game.kt`, `app/src/main/kotlin/dev/neolao/omniretro/options/SystemDefaults.kt`, `app/src/main/kotlin/dev/neolao/omniretro/bios/BiosRefresh.kt`_

## BIOS folder
The folder the user picks to hold BIOS files, read only, kept across restarts; it can be removed (its files are not touched) and is flagged when it cannot be reached.
**Do not confuse with:** ROM folder, Save folder.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/settings/BiosFolderChoice.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/BiosSection.kt`_

## Header (copier header)
Bytes some dumps carry in front of the game that the game database leaves out (ADR 025): the 512 bytes a SNES backup unit (copier) added, told by a file of 512 bytes plus whole kilobytes; the 128-byte Atari 7800 header holding "ATARI7800"; the 64-byte Lynx header starting with "LYNX". The content CRC leaves it out, so a headered and a clean dump of one game have the same CRC and match the game database; for these systems a zip entry's stored CRC is not trusted and the content is read; the launch of a listed zip compares the same CRC.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/ContentCrc.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`_

## Folder hint
How the library places a file of an extension several consoles use (`.bin`, `.chd`): the ROM folder's own name, then each folder above the file, is compared, whatever case, spaces and punctuation, with the folder names of Mega Drive ("Mega Drive", "Genesis", "md"…), Atari 2600 ("Atari - 2600", "2600", "VCS"…) and Atari 7800 ("Atari - 7800", "7800") for a `.bin`, and of PlayStation ("PlayStation", "PSX", "PS1"…), Sega CD ("Sega CD", "Mega CD", "SCD"…) and PC Engine CD ("PC Engine CD", "PCE-CD", "TurboGrafx-CD"…) for a `.chd`, and the first that matches gives the system; otherwise the file is not listed. A folder named "Arcade" or "FBNeo" above a zip makes it an arcade game whatever it holds. Only the library scan reads it; the launch reuses the system the scan stored, and such a file picked by the user is refused (ADR 021, 025).
**Do not confuse with:** System (the result the hint decides), ROM folder (one of the names the hint reads).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/FolderHint.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`_

## Theme
The look of the menus, chosen in Settings under Appearance: Light, Dark or Automatic (the default), which follows the phone's dark mode. A change applies at once to the library, Settings and the setup; the game screen, its pause panel and touch editor included, is always dark.
**Do not confuse with:** Display settings (how the game picture itself is drawn).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/settings/ThemeChoice.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/ThemeSection.kt`, `app/src/main/kotlin/dev/neolao/omniretro/ui/OmniRetroTheme.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/GameActivity.kt`_

## Focus ring
The visible selection drawn around the element a gamepad or a remote has selected: a ring with a halo outside it, following the element's shape, the element growing slightly unless the phone's animations are off. Every button, row, card and tab draws the same ring.
**Do not confuse with:** the selected tab or chosen option (a state that stays while the selection moves elsewhere).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/ui/FocusRing.kt`, `app/src/main/kotlin/dev/neolao/omniretro/ui/AppButton.kt`, `app/src/main/kotlin/dev/neolao/omniretro/ui/Rows.kt`_

## Screen layout
How the two Nintendo DS screens are shown, chosen separately for portrait and for landscape: Stacked (one above the other, with a gap between screens of None, Small, Medium or Large), Side by side, Big + small (one screen large, the other small beside it at half or a third of its size; Swap screens makes the lower screen the big one) or One large screen, each with Swap screens. By default portrait is Stacked and landscape Side by side; there is no Automatic layout any more, and a console saved on Automatic reads as those defaults. It is set for the console and can be overridden per game, field by field ("System" follows the console); in One large screen the player switches between the top and bottom screen, and each game reopens on the screen it showed last. The app tells the core which layout to draw and sizes the picture to match; in portrait the lower screen stays clear of the touch controls, in landscape the picture keeps its full size under them.
**Do not confuse with:** the aspect ratio (the shape the picture is stretched to).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/display/DsScreens.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/DsLastScreens.kt`_

## Stylus
A finger used on the Nintendo DS lower (touch) screen: a touch that starts there, away from any touch control, is sent to the game at that spot until it lifts; it never presses a touch control, even after sliding off the screen.
**Do not confuse with:** touch controls (the on-screen gamepad buttons).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/touch/Stylus.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/TouchControls.kt`_

## Arcade game (romset)
A coin-op game played by FinalBurn Neo, stored as a romset: one zip whose name (lowercase, without `.zip`) is the game's identity, since the core cannot run a renamed set. The library lists a zip as arcade when a folder above it is named Arcade or FBNeo, or when it holds no ROM of another system and the arcade list knows its name; its favorites and launch history are keyed by the CRC of that name, not of the content (ADR 033). Its picture size and orientation come from the arcade list, its buttons from the core once it runs, and a set with missing ROMs is reported as incomplete.
**Do not confuse with:** ROM (a single game file found by its extension), Parent romset.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeList.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/FolderHint.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/IncompleteGame.kt`_

## Parent romset (clone)
A clone is an arcade game version (another region or revision) whose zip holds only the files that differ from its parent romset; it needs the parent's zip, under the parent's romset name, in the same ROM folder. The launch copies both, and refuses a clone whose parent is missing with a message naming the parent zip.
**Do not confuse with:** Neo Geo BIOS (also a required romset, but found among the BIOS files).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeLaunch.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeList.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`_

## Neo Geo BIOS
`neogeo.zip`, the BIOS romset every Neo Geo arcade game needs. It is a required BIOS, known by its name only, found in the BIOS folder or a ROM folder and copied into the core's system directory; an arcade game whose BIOS is `neogeo` does not start while the copy is missing, and the message names the file.
**Do not confuse with:** Neo Geo Pocket (a handheld system, with no BIOS in the catalog).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/bios/BiosCatalog.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeLaunch.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Disc image (disc system)
A game of a disc console: PlayStation, Sega CD and PC Engine CD, stored as a `.chd`, a `.cue` with its `.bin` tracks, or (PlayStation) a `.pbp`, placed by the folder hint (a `.pbp` no folder places is a PSP game), and PSP, an `.iso` or `.cso` placed by its extension. Too big to copy at each launch, a bare disc image and the files of its disc set are read in place from its ROM folder; a zipped one, and a PSP `.pbp` (an executable the core opens by path), is copied like any ROM. The game database knows no disc game yet, so the library shows it by its file name, or a disc set by its name.
**Do not confuse with:** ROM (a cartridge file, copied before the core runs it).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/FolderHint.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscLaunch.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/CoreSession.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`, `app/src/main/assets/gamedb/psp.tsv`_

## Serial (disc serial)
The number a disc carries that names its game and region (`SLUS-00708` for PlayStation, `ULUS-10041` for PSP, the product number of a Sega CD header). OmniRetro reads it in the disc to find the game's title, and never uses it to name a save (ADR 049).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscSerial.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/SerialDatabase.kt`_

## Disc set
One game made of several disc files: a `.cue` and its `.bin` tracks, or several discs listed by an `.m3u` or named alike but for "(Disc 1)", "(Disc 2)"… (the `.m3u` decides when they disagree). The library lists it once, keyed by its disc 1 (a `.cue`'s CRC is the `.cue` file's); its save and save states are named after the set, and its save takes over disc 1's when it has none. The core gets every file of the set, with an `.m3u` (the player's or a generated one) when there are several discs; the pause panel's **Change disc** swaps them.
**Do not confuse with:** Disc image (one file of a set), Disc sheet (the text file that lists the set's files).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscSet.kt`, `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscLaunch.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/Game.kt`, `app/src/main/kotlin/dev/neolao/omniretro/save/DiscSaveTakeover.kt`, `app/src/main/kotlin/dev/neolao/omniretro/game/DiscChoice.kt`_

## Disc sheet
A small text file that lists a disc game's files: a `.cue` names its `.bin` tracks on its FILE lines, an `.m3u` names one disc per line. The library reads it (64 KiB at most) and stores the names it lists in the index; a zipped sheet is not read.
**Do not confuse with:** Disc image (holds the game data; a sheet only points to it).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscSet.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`, `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryIndex.kt`_

## Region BIOS (Sega CD)
The Sega CD BIOS of one region (`bios_CD_U.bin` USA, `bios_CD_E.bin` Europe, `bios_CD_J.bin` Japan), required: a Sega CD game starts only when a BIOS of a region in its file name's tags ("(USA, Europe)"; any of the three without a region tag or for World) is usable. Otherwise the launch is refused, naming the files, and a file with the right name but other content is reported as not the right version.
**Do not confuse with:** Neo Geo BIOS (one required file, known by its name only).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/bios/DiscBiosGate.kt`, `app/src/main/kotlin/dev/neolao/omniretro/bios/BiosCatalog.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Core requirement
What a core needs from the phone before a game may start, checked at every launch from the library or the phone's files (ADR 034): OpenGL ES 3 for the Nintendo 64 and PSP cores, and for PSP its core files. A phone without OpenGL ES 3 is told it cannot run that system's games; a game is never started half-ready.
**Do not confuse with:** BIOS (a file the user supplies; a core requirement is met by the phone or by the app itself).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/bios/CoreGate.kt`, `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`_

## Core files (bundled core assets)
Files a core reads from its system directory that ship inside the app, not supplied by the user: the PSP fonts and compatibility list (`ppsspp.zip`, unpacked to `PPSSPP/`). They are unpacked once, at the first launch that needs them, and again when the bundled version changes or a previous unpacking was interrupted; a failure (no space, a refused archive, a storage error) stops the launch with its reason.
**Do not confuse with:** BIOS (user-supplied, recognized by size and CRC).
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/bios/CoreAssets.kt`, `app/src/main/kotlin/dev/neolao/omniretro/bios/CoreGate.kt`, `app/src/main/jniLibs/README.md`_

## Television
A device whose Android is a TV edition: Android TV, Google TV, a streaming stick. It shows the same screens as a phone, used with a remote, hides what needs touch, and plays with a gamepad only. A phone or tablet mirrored on a TV is not a television.
**Do not confuse with:** the TV picture shape (4:3) in the display settings.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/ui/Television.kt`_

## Folder browser
OmniRetro's own screen to choose a folder, shown only when Android's folder picker is missing. It needs the access to files, asked for when it opens.
**Do not confuse with:** the system folder picker, which belongs to Android and gives access to one folder at a time.
_Sources: `app/src/main/kotlin/dev/neolao/omniretro/settings/FolderBrowserActivity.kt`, `app/src/main/kotlin/dev/neolao/omniretro/folder/FolderDocumentsProvider.kt`_

## Sync (Google Drive)
What the `drive` build does with the saves and save states of the save folder: before a game and when the library is back on screen, each side gets what changed on the other. Not in the released build.
**Do not confuse with:** Syncthing or any other tool of the player that syncs the save folder itself; and "conflict", used for both, is a file changed on two devices since they last agreed.
_Sources: `app/src/drive/kotlin/dev/neolao/omniretro/sync/SyncRun.kt`, `app/src/main/kotlin/dev/neolao/omniretro/sync/SaveSync.kt`_
