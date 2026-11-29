# Changelog

All notable changes to this project are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Users can open a Game Boy Advance game (`.gba`, or a `.zip` holding one) from the file picker and play it in the app, with sound and a connected gamepad.
- In-game saves are kept between sessions: they are written whenever you leave the game screen, safely (an interrupted write never damages the previous save), and an unreadable save or a failed write is reported instead of being silently lost.
