---
status: todo
---
# Compact Image Filter Control

## Description
In the display settings, the image filter (Auto, Sharp, Smooth, LCD, CRT) is a vertical list of radio buttons that makes the form long, in the pause menu and in the console's display screen. Replace it with a more compact control, for example a dropdown or a row of segmented buttons, so the form is shorter and the other settings are reachable with less scrolling.

## Acceptance Criteria
- [ ] The image filter takes noticeably less height than the current list of five radio buttons, on the pause menu's Display screen and on the console's display settings.
- [ ] The player can still pick each filter (Auto, Sharp, Smooth, LCD, CRT), the chosen one is visible without opening anything else, and the choice is saved as before.
- [ ] The control works with touch, a gamepad or TV remote (visible focus), and stays readable at font scale 1.3, in French and in English.

## Notes
The choice-in-a-dialog pattern is already the rule for multi-option settings (memory: choice-in-dialog): consider a row showing the current value that opens the choice dialog, versus segmented buttons. Strings: `display_filter*` in `res/values` and `res/values-fr`. The Auto entry shows its resolved filter ("Auto (LCD)").
