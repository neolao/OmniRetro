---
status: todo
---
# Game Sound Lost After Returning To The App

## Description
Sometimes, when the player returns to OmniRetro with a game running, the game has no sound anymore, and only closing and reopening the app brings it back. The audio must resume by itself when the app comes back to the foreground.

## Acceptance Criteria
- [ ] After sending the app to the background and bringing it back during a game, the game's sound plays again without restarting the app.
- [ ] The sound also resumes after other interruptions that take audio focus (a phone call, another app playing sound, a notification) once they end.
- [ ] When the sound cannot be resumed, the app says so instead of staying silent.
- [ ] A test reproduces the lost sound first (audio state after pause and resume), then passes after the fix.

## Notes
Reported by the Product Owner on the phone, intermittent ("sometimes"); the exact trigger is not known. To diagnose first: how the audio output and audio focus are handled when the game screen goes to the background and comes back (the game runs in its own `:game` process; see `.vibe/modules/game.md`).
