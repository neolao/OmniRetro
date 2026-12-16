package dev.neolao.omniretro.bios

import dev.neolao.omniretro.rom.AssetsFailure
import dev.neolao.omniretro.rom.Core

/** What a core needs on the phone before it can start a game. */
sealed interface CoreRequirement {
    /** The phone does OpenGL ES 3. */
    data object Gles3 : CoreRequirement

    /**
     * Files the core reads from its system directory, shipped as the asset [archive]: it holds the folder [folder] and is
     * unpacked into `<system directory>/<folder>`. [version] names the archive content (its SHA-256 prefix) and
     * [unpackedBytes] is the size of everything it holds once unpacked.
     */
    data class BundledAssets(
        val archive: String,
        val folder: String,
        val version: String,
        val unpackedBytes: Long,
    ) : CoreRequirement
}

/** The cores that need more than a phone with the cores' usual libraries; every other core has no row. */
val CORE_REQUIREMENTS: Map<Core, List<CoreRequirement>> =
    mapOf(
        Core.MUPEN64PLUS_NEXT to listOf(CoreRequirement.Gles3),
        Core.PPSSPP to
            listOf(
                CoreRequirement.Gles3,
                CoreRequirement.BundledAssets("ppsspp.zip", "PPSSPP", "4c4c4fad", 17_125_388L),
            ),
    )

/** What a launch with a core may do: start, or stop because a requirement is not met. */
sealed interface CoreGate {
    data object Go : CoreGate

    /** The core needs OpenGL ES 3 and the phone does not do it. */
    data object NeedsGles3 : CoreGate

    /** The core's bundled files could not be put in place. */
    data class AssetsFailed(
        val reason: AssetsFailure,
    ) : CoreGate
}

/**
 * Whether a game of [core] may start. [gles3] tells if the phone does OpenGL ES 3; [prepareAssets] puts a core's bundled
 * files in place and returns why it could not. It is not called when the phone cannot run the core.
 */
fun checkCore(
    core: Core,
    gles3: Boolean,
    prepareAssets: (CoreRequirement.BundledAssets) -> AssetsFailure?,
): CoreGate {
    val requirements = CORE_REQUIREMENTS[core].orEmpty()
    if (CoreRequirement.Gles3 in requirements && !gles3) {
        return CoreGate.NeedsGles3
    }
    for (assets in requirements.filterIsInstance<CoreRequirement.BundledAssets>()) {
        val failure = prepareAssets(assets)
        if (failure != null) {
            return CoreGate.AssetsFailed(failure)
        }
    }
    return CoreGate.Go
}
