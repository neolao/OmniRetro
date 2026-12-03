# Module: cover
**Role:** Pure (no Android types) box-art rules: the libretro-thumbnails "Named_Boxarts" URL of a game from its system and title (forbidden name characters replaced by `_`, percent-encoded, over HTTPS from GitHub), the placeholder initials and hue of a title, and the in-process set of cover URLs the server answered "not found" for.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/cover/Cover.kt`
**Exports:** `coverUrl(system, title): String?` (null for a system without thumbnails repository), `coverInitials(title)`, `coverHue(title)`, `MissingCovers` (`add`, `contains`)
**Depends on:** `modules/rom.md`
