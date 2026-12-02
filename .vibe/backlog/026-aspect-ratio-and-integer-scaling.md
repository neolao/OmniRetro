---
status: in_progress
depends_on: [011]
---
# Aspect Ratio And Integer Scaling

## Description
The user chooses how the picture fills the screen: original aspect, 4:3, stretched, and an integer zoom for sharp pixels.

## Acceptance Criteria
- [ ] In the settings, per system, the user picks the aspect ratio: core default, 4:3, 16:9 or stretched to the screen
- [ ] With integer scaling on, each game pixel is drawn as a whole number of screen pixels, and the picture is centred
- [ ] The choice applies in both orientations and survives an app restart

## Notes
LibretroDroid offers `setViewport(RectF)` and `ViewportAlignment`, not an aspect-ratio setting: compute the viewport from the core's geometry. Check in framing whether the shader path (item 011 display filters) interacts with integer scaling.
