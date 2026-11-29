# Module: settings
**Role:** Settings screen (save folder entry, copy of app saves into a newly chosen folder) and the Android wiring of the save folder: stored choice, persisted permission, resolution of the current save root, shared folder-choice flow.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/settings/Settings.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/SaveFolderChoice.kt`, `app/src/main/kotlin/dev/neolao/omniretro/settings/SettingsActivity.kt`
**Exports:** `Settings(context).saveFolderUri`, `saveRoot(context): SaveRoot`, `chooseSaveFolder(context, tree): FolderChoice`, `countAppSaves(context)`, `copyAppSavesToChosenFolder(context): CopyReport?`, `SettingsActivity`
**Depends on:** `modules/save.md`, `modules/folder.md`, `modules/rom.md`
