---
status: todo
depends_on: [072]
---
# GameCube Trial On Vulkan

## Description
The GameCube trial app can also run Dolphin on Vulkan, to compare it with OpenGL ES on the Product Owner's phone and decide whether Vulkan is worth keeping in our fork of LibretroDroid.

## Acceptance Criteria
- [ ] In the trial app, the same game runs on OpenGL ES or on Vulkan, the choice being a setting.
- [ ] A written comparison on the Product Owner's phone (frame rate, picture faults, heat if noticeable) decides whether Vulkan is kept, and is recorded as an ADR.

## Notes
- LibretroDroid handles OpenGL ES only (no `vk*` symbol in 0.14.0, checked on 2026-12-09; nothing about Vulkan in our fork, checked on 2026-12-25). It means providing `retro_hw_render_interface_vulkan` to the core; for display, a bridge to the existing GL pipeline through `AHardwareBuffer` is preferred over a full Vulkan swapchain, so shaders, picture rectangle and DS layouts stay unchanged.
- The Product Owner accepts changing our fork of LibretroDroid for this (2026-12-09).
- 2026-12-26: the Product Owner finds OpenGL ES smooth everywhere on a Pixel 9a, so Vulkan would not be felt there. Waits for their choice: keep this trial, or drop it.
