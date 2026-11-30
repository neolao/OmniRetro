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
