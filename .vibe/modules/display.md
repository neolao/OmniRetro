# Module: display
**Role:** Pure (no Android types) picture settings of a system: the filter (Auto, Sharp, Smooth, LCD, CRT) and the HD mode with its quality, their stored ids and the defaults written once, and the rule choosing what the picture is drawn with (HD mode replaces the filter, Auto picks LCD on a handheld and CRT on a television, a device without GLES 3 plays Low quality whatever is stored).
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/display/Shader.kt`
**Exports:** `Filter` (stable `id`, `fromId`), `HdQuality` (stable `id`, `fromId`), `DisplaySettings` (`DEFAULT`: Auto, HD off, Medium), `displaySettingsOf(filterId, hdMode, qualityId)`, `Shader`, `shaderFor(settings, screen, hdCapable)`, `effectiveQuality(settings, hdCapable)`, `autoFilter(screen)`
**Depends on:** `modules/rom.md` (`ScreenKind`)
