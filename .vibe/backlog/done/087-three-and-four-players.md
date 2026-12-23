---
status: done
depends_on: [010]
---
# Three And Four Players

## Description
Item 010 plays two players with two gamepads on home consoles. Most consoles only reach players 3 and 4 through a multitap adapter, which each emulator core enables through its own option. Let up to four gamepads play on the consoles and games that support it, each gamepad being the next player.

## Acceptance Criteria
- [x] On a console whose emulator supports a multitap (e.g. Super Nintendo, PlayStation, Mega Drive, PC Engine) or four controllers natively (Nintendo 64), a 3rd and a 4th connected gamepad control players 3 and 4 in a game that supports them
- [x] A console that cannot take more than two players keeps today's behaviour: extra gamepads do not play
- [x] Each player gets the console's own controller type

## Notes
Split out of item 010 by the PO on 2026-12-18 (ADR 038). The engine handles at most 4 ports. How each core plugs players 3 and 4 is in ADR 050.

Done on 2026-12-23 (ADR 050). Checked on the emulator with four simulated USB gamepads and home-made test programs on NES, PC Engine, Super Nintendo, PlayStation and Mega Drive (Team Player and 4-Way Play). Not checked: Nintendo 64, Arcade, Sega CD, PC Engine CD, J-Cart cartridges, and any real game for 3 or 4 players.
