---
status: done
depends_on: [034, 050]
---
# PC Engine CD

## Description
PC Engine CD games (CD-ROM², Super CD-ROM², Arcade CD-ROM²) come as .cue + .bin or .chd discs and need the player's "System Card" BIOS. OmniRetro lists and plays them like the other disc games of item 034, with the disc set, Change disc and missing-file rules already in place.

## Acceptance Criteria
- [x] A PC Engine CD game in .cue + .bin or .chd, in a ROM folder named like the console (for example "PC Engine CD", "PCE-CD", "TurboGrafx-CD"), appears once in the library and starts
- [x] Without the required System Card BIOS, the game does not start and the message names the BIOS file and where to put it; Settings › BIOS lists it
- [x] HuCard games (.pce) keep working as before

## Notes
Split out of item 034 by the PO on 2026-12-17. Item 050 notes that PC Engine CD belongs to the disc games work. Check which core option or core (Mednafen PCE Fast vs Mednafen PCE) reads CD images and which BIOS file names it expects (non vérifié).

Done on 2026-12-23 (ADR 048). The bundled core reads the discs but had no disk control: patched and rebuilt from the same commit. Checked on emulators (64-bit and 32-bit) with a test BIOS and test discs made for it; no real PC Engine CD game was played.
