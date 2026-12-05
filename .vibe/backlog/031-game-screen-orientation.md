---
status: in_progress
depends_on: [002]
---
# Game Screen Orientation

## Description
The user chooses how the game screen turns: automatic rotation by default, or locked in landscape or in portrait whatever the phone's position.

## Acceptance Criteria
- [ ] By default (Auto), the game screen follows the phone's rotation, in portrait and landscape
- [ ] In the settings, the user can lock the game screen in Landscape or in Portrait; the game then stays in that orientation when the phone turns
- [ ] Turning the phone or changing the setting never restarts the running game nor loses its progress
- [ ] The choice survives an app restart

## Notes
Applies to the game screen. Each orientation has its own touch layout (items 009 and 030). Open question for framing: also allow the choice per system (for example landscape for PSX, auto for GBA). Today the game activity is recreated on rotation: check that LibretroDroid keeps the running game across a configuration change, or handle rotation without recreating the activity.
