---
status: todo
depends_on: [010]
---
# Three And Four Players

## Description
Item 010 plays two players with two gamepads on home consoles. Most consoles only reach players 3 and 4 through a multitap adapter, which each emulator core enables through its own option. Let up to four gamepads play on the consoles and games that support it, each gamepad being the next player.

## Acceptance Criteria
- [ ] On a console whose emulator supports a multitap (e.g. Super Nintendo, PlayStation, Mega Drive, PC Engine) or four controllers natively (Nintendo 64), a 3rd and a 4th connected gamepad control players 3 and 4 in a game that supports them
- [ ] A console that cannot take more than two players keeps today's behaviour: extra gamepads do not play
- [ ] Each player gets the console's own controller type

## Notes
Split out of item 010 by the PO on 2026-12-18 (ADR 038). The engine handles at most 4 ports. Which core option enables the multitap per console is not verified yet (non vérifié).
