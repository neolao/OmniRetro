---
status: todo
depends_on: [105]
---
# Vulkan Option For GameCube

## Description
The player can choose how GameCube games are drawn: OpenGL ES, the default, or Vulkan. The Product Owner wants the option even though OpenGL ES is smooth on their Pixel 9a (2026-12-26: "Je veux quand même une option vulkan").

## Acceptance Criteria
- [ ] The GameCube settings have a choice "OpenGL ES" or "Vulkan"; it applies at the next launch of a game, and the game runs with the chosen one.
- [ ] With Vulkan, the picture filters, the picture position, the touch controls, pause, save states and coming back to the app work as with OpenGL ES.
- [ ] On a device that cannot run it, the choice is not offered, or the game falls back to OpenGL ES and says so.
- [ ] A trial APK is tried by the Product Owner before release, and a short comparison (speed shown on screen, picture faults) is recorded in an ADR.

## Notes
- LibretroDroid handles OpenGL ES only (no `vk*` symbol in 0.14.0, checked on 2026-12-09; nothing about Vulkan in our fork, checked on 2026-12-25). It means providing `retro_hw_render_interface_vulkan` to the core; for display, a bridge to the existing GL pipeline through `AHardwareBuffer` is preferred over a full Vulkan swapchain, so shaders, picture rectangle and DS layouts stay unchanged.
- The Product Owner accepts changing our fork of LibretroDroid for this (2026-12-09).
- The Dolphin core accepts Vulkan >= 1.0 (its info file, 2026-12-25).
