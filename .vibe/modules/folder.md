# Module: folder
**Role:** Pure folder port used by the save code, with two adapters: an app-private `java.io` folder and a folder picked with the system folder picker (Storage Access Framework, through `DocumentsContract`); every failure surfaces as an `IOException`.
**Files:** `app/src/main/kotlin/dev/neolao/omniretro/folder/Folder.kt`, `app/src/main/kotlin/dev/neolao/omniretro/folder/TreeFolder.kt`, `app/src/main/kotlin/dev/neolao/omniretro/folder/DocumentStore.kt`
**Exports:** `Folder` (`find`, `names`, `subfolder`, `create`, `rename`, `delete`, `read`, `writeSynced`), `Entry`, `FileFolder(dir)`, `TreeFolder.root(resolver, tree)`, `TreeFolder.displayName()`
**Depends on:** none (Android `DocumentsContract` in `DocumentStore.kt` only)
