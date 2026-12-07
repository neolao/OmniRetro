package dev.neolao.omniretro.bios

/** What reading the BIOS folder gave: the [pass] (null only when no folder is set) and the [state] to show. */
data class BiosFolderOutcome(
    val pass: BiosFolderPass?,
    val state: BiosFolderState,
)

/**
 * Decides the outcome for the folder at [uri] (null when none is set). A folder with no read grant left, or that
 * [scan] cannot list, is [BiosFolderPass.Unreachable], never a null pass: a null pass means no folder, so its copy would be deleted.
 * [nameOf] gives the name to show once the folder is listed.
 */
fun readBiosFolderOutcome(
    uri: String?,
    permitted: Boolean,
    scan: () -> BiosFolderPass,
    nameOf: () -> String,
): BiosFolderOutcome {
    if (uri == null) {
        return BiosFolderOutcome(null, BiosFolderState.None)
    }
    if (!permitted) {
        return BiosFolderOutcome(BiosFolderPass.Unreachable, BiosFolderState.Unreachable)
    }
    val pass = scan()
    if (pass is BiosFolderPass.Unreachable) {
        return BiosFolderOutcome(pass, BiosFolderState.Unreachable)
    }
    return BiosFolderOutcome(pass, BiosFolderState.Chosen(nameOf()))
}
