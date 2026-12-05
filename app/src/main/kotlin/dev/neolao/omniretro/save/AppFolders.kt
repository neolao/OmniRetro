package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import java.io.File
import java.io.IOException

private const val SET_ASIDE_DIR = "set-aside"
private const val BACKUPS_DIR = "backups"

/** Where a session's bytes go when the save changed meanwhile: `set-aside/<system>` under [filesDir], created. */
fun setAsideFolder(
    filesDir: File,
    system: String,
): Folder? = systemFolder(filesDir, SET_ASIDE_DIR, system, create = true)

/** Where saves are copied before being overwritten: `backups/<system>` under [filesDir]; null when absent and not [create]d. */
fun backupsFolder(
    filesDir: File,
    system: String,
    create: Boolean,
): Folder? = systemFolder(filesDir, BACKUPS_DIR, system, create)

/** Throws [IOException] when the folder cannot be opened or created. */
private fun systemFolder(
    filesDir: File,
    parent: String,
    system: String,
    create: Boolean,
): Folder? = FileFolder(File(filesDir, parent)).subfolder(system, create)
