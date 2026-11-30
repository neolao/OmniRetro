# Module: app
**Role:** Android application: the application object owning the game library (index file, bundled game databases, app-wide scan scope), the home screen listing the library's games (tap to play, empty states, scan on each return) with a ROM picker and a Settings entry, and the game screen running an embedded Libretro core.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/MainActivity.kt`, `app/src/main/kotlin/dev/neolao/omniretro/OmniRetroApplication.kt`, `app/src/main/kotlin/dev/neolao/omniretro/AppInfo.kt`, `app/src/main/kotlin/dev/neolao/omniretro/ui/OmniRetroTheme.kt`
**Exports:** `MainActivity`, `OmniRetroApplication` (`library`, `romFolderTree(folderId)`), `AppInfo.NAME`, `OmniRetroTheme(content)`
**Depends on:** `modules/rom.md`, `modules/game.md`, `modules/settings.md`, `modules/library.md`, `modules/folder.md`
