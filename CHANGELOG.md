# Changelog

All notable changes to this project are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Users can open a Game Boy Advance game (`.gba`, or a `.zip` holding one) from the file picker and play it in the app, with sound and a connected gamepad.
- In-game saves are kept between sessions: they are written whenever you leave the game screen, safely (an interrupted write never damages the previous save), and an unreadable save or a failed write is reported instead of being silently lost.
- Users can choose the folder where saves are kept, from a new Settings screen, so a tool such as Syncthing can share them with a handheld: saves go in one subfolder per system (`gba/<game>.srm`), are read fresh at each game start, Syncthing conflict copies are ignored, a save changed on another device during play is never overwritten (your progress is set aside instead), and an unreachable folder is reported with a way to choose another one.
- Users can add their ROM folders in Settings and find their games listed on the home screen, recognized by name through the libretro database (or shown by file name), zipped games included: the list follows files added or removed (for example by Syncthing) each time the home screen comes back, a tap starts the game with its own save, and a folder that can no longer be reached is flagged in Settings until it is chosen again.
- On first launch, and at each launch until a ROM folder is added, a short two-step setup asks for your ROM folders and your save folder, explains what each is for and lets you skip either; it can be opened again from Settings with "Set up again".
- The home screen shows "Looking for games… N found" while it scans your ROM folders, and games appear in the list as they are found.
- OmniRetro has its own launcher icon, a white gamepad on a violet-blue background, with adaptive and themed (monochrome) variants.
- Without a gamepad, Game Boy Advance games show on-screen touch controls (D-pad, A, B, L, R, Start, Select) next to the game picture: several buttons can be pressed at once, the D-pad has diagonals, a spot between A and B presses both, the controls hide as soon as a gamepad is connected and come back when it is disconnected, and a short vibration on each press can be turned off in Settings with "Vibrate on touch".
- During a Game Boy Advance game, Back pauses it and opens a menu to quick save, quick load, save to or load from 4 slots (each with a screenshot and its date) and quit; states are kept in the save folder next to the save so they sync, an unreadable state is reported as such, and leaving a game keeps its exact state so reopening it resumes where you left off ("Resume where I left off" in Settings, on by default), asking which progress to keep when the save changed on another device.
- During a Game Boy Advance game, the pause menu can restart the game from the beginning (after a confirmation; the in-game save is kept) and change how the picture looks: a filter (Auto, Sharp, Smooth, LCD, CRT; Auto picks LCD on handhelds) or an HD mode with Low, Medium or High quality; the frozen picture is redrawn at once without the game moving on, and the same per-system setting is in Settings under "Display — Game Boy Advance".
