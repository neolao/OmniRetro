---
status: blocked
---
# GameCube and Vulkan Trial

## Description
Add a GameCube core and measure whether Vulkan rendering is worth a LibretroDroid fork: run the game first on OpenGL ES, then on Vulkan through a forked LibretroDroid, and compare. Deferred on purpose: the PO wants to wait until the app is further along (2026-12-09); the PO accepts forking LibretroDroid for this.

## Acceptance Criteria
- [ ] A GameCube game launches from the library and plays with sound on OpenGL ES
- [ ] The same game can run on Vulkan through the forked LibretroDroid, the choice of renderer being switchable for the comparison
- [ ] A written comparison (frame rate, picture faults, heat or battery if visible) on the PO's device decides whether Vulkan is kept, and is recorded as an ADR

## Notes
- LibretroDroid 0.14.0 handles only OpenGL ES: its `liblibretrodroid.so` links `libEGL.so` and `libGLESv3.so`, no `libvulkan.so`, and has no `vk*` symbol (checked with `readelf -d` and `strings` on 2026-12-09). A core asking for a Vulkan context is refused.
- Vulkan in the fork means providing `retro_hw_render_interface_vulkan` to the core; for display, a bridge to the existing GL pipeline through `AHardwareBuffer` is preferred over a full Vulkan swapchain, so shaders, picture rectangle and DS layouts stay unchanged.
- Open: the GameCube core (Dolphin libretro) and its Android arm64 build are not confirmed; a newer LibretroDroid may already handle Vulkan (not checked). Dolphin is heavy: the emulator cannot judge performance, the PO's device test can.
- Low priority: not before the current backlog order.

## Blocked
The comparison needs the Product Owner's own phone (frame rate, picture faults, heat) and a GameCube game of theirs, which an unattended run cannot supply; the emulator cannot judge Dolphin's performance. The item also says "not before the current backlog order". Running `/vibe:feature 072` puts it back in play once the PO has a phone and a game ready.
