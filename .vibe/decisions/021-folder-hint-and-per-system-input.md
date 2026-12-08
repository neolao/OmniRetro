---
date: 2026-12-08
status: accepted
---
# Folder hint for ambiguous extensions, per-system input tables
**Context:** Adding Mega Drive, Master System and Game Gear (item 048). Mega Drive dumps also come as `.bin`, an extension that disc games will use later, and the Mega Drive pad labels and 6-button device differ from the RetroPad.
**Decision:** The system stays decided by extension; an ambiguous extension (`.bin`) is resolved by the library scan from a folder hint, one pure function in `rom/` (any folder above the file, or the ROM folder's own name, normalised against a table of Mega Drive names); the library launch reuses the system the scan stored for the game, and the file picker gives no hint. Per-system input facts live in tables like ADR 020: a touch label table (Mega Drive A/B/C on RetroPad Y/B/A, Master System and Game Gear 1/2 on B/A) and a libretro controller table (Mega Drive "MD Joypad 6 Button" on port 0), applied before a state is restored.
**Reason:** The launch re-resolves the file name, so it must reach the scan's answer, and the folder names may differ by then (renamed folder): the stored system is that answer; tables keep each system one row, testable on the JVM.
**Rejected alternatives:** a `RomName` value type carrying the hint (new type in a code base of plain names, same call sites); the launch reading the folder names again (they may have changed since the scan, so a listed game could fail to start); a 3-button device switched to 6 buttons when a gamepad connects (more coupling for the same result, the touch pad sends only A/B/C).
