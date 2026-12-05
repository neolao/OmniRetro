---
status: in_progress
depends_on: [023, 026]
---
# Import And Export A Game Config

## Description
The user exports the settings of a game to a file and shares it, and another user imports it. People can then share configs that run well on a given phone model.

## Acceptance Criteria
- [ ] From a game's menu, the user exports its config to a file through the Android share sheet; the file holds that game's core option overrides, display settings (filter, HD mode, aspect ratio, integer scaling), plus the phone model, Android version and OmniRetro version it was made on
- [ ] Importing a config file onto a game shows the phone model it was made for and what it will change, and applies it only after the user confirms
- [ ] A file that is not a valid config is refused with a message, and nothing changes
- [ ] A config made for another system or core is not refused: the user sees a warning naming that system, and can still apply it after confirming
- [ ] An option the local core no longer knows is skipped and listed to the user; the rest of the config still applies

## Notes
Touch control layout is excluded: it is a personal setting, not tied to a game. Format: a small readable file (for example JSON with a format version) so people can post it anywhere. Gamepad bindings are excluded too: they depend on the user's controller. Open question for framing: match the game by its identity (CRC/serial from item 006) so a config can be imported on the same game under another file name.
