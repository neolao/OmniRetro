---
status: in_progress
depends_on: [009]
---
# Add And Remove Touch Buttons

## Description
The user hides the virtual buttons they never use and adds shortcut buttons, such as a button combination or quick actions.

## Acceptance Criteria
- [ ] In the touch controls edit mode, the user hides any button of the system's layout and shows it again
- [ ] The user adds a combination button that presses several game buttons at once (for example A+B)
- [ ] The user adds action buttons for features that exist in the app (quick save, quick load, fast forward, rewind, open the menu); an action whose feature is not available for this core is not offered
- [ ] Added and hidden buttons are saved with the system's layout and restored at the next game

## Notes
Action buttons depend on their features: quick save/load (item 005), fast forward (024), rewind (025). Offer only those already built when this item is done, and let the later items add theirs.
