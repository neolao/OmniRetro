package dev.neolao.omniretro.settings

/** The last path segment of a tree document id ("primary:Roms/Mega Drive" gives "Mega Drive"), the name shown when the folder cannot be read. */
internal fun lastSegmentOf(documentId: String): String = documentId.substringAfterLast('/').substringAfterLast(':')
