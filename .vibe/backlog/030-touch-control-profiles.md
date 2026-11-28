---
status: todo
depends_on: [009]
---
# Touch Control Profiles

## Description
The user keeps several named virtual gamepad layouts (profiles) and picks which one a system uses by default and which one a given game uses instead, for example a "fighting" profile for one game and a "minimal" one for another.

## Acceptance Criteria
- [ ] User can create a profile (empty from the default layout, or as a copy of another), rename it and delete it; the default profile of a system cannot be deleted
- [ ] Each system has a default profile, chosen in the settings, used by all its games
- [ ] From the in-game menu, the user picks another profile for the current game only, and that game uses it at every start until reset to the system default
- [ ] Editing a profile (item 009) changes it everywhere it is used; deleting a profile used by a game returns that game to the system default, after a confirmation naming the games concerned

## Notes
A profile belongs to one system, since its buttons depend on the system's controller; it keeps one layout per orientation. Profiles and their assignment to systems and games stay on the device, like the rest of the touch layout (never in the config folder of item 028 nor in a shared game config of item 027). Open question for framing: allow a profile to be shared between systems with the same buttons (for example GB and GBC).
