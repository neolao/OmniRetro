package dev.neolao.omniretro.settings

/**
 * Whether the home should open the setup: on every fresh open until a ROM folder exists.
 * A skipped setup is not remembered, and the save folder never brings it back.
 */
fun shouldShowSetup(
    freshOpen: Boolean,
    romFolderUris: List<String>,
): Boolean {
    if (!freshOpen) {
        return false
    }
    return romFolderUris.none { it.isNotBlank() }
}
