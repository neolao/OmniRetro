package dev.neolao.omniretro.share

import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.GameOverrides
import dev.neolao.omniretro.options.effectiveMultitap

/** The game an import is aimed at: the one whose menu was opened. */
data class ImportTarget(
    val system: String,
    val core: String,
    val gameName: String,
    val gameKey: String,
)

/** One option whose value changes; [old] and [new] are null when the core default is in force. */
data class OptionChange(
    val key: String,
    val label: String,
    val old: String?,
    val new: String?,
)

enum class DisplayField {
    Filter,
    HdMode,
    HdQuality,
    Aspect,
    IntegerScaling,
    DsLayoutPortrait,
    DsLayoutLandscape,
    DsSwapPortrait,
    DsSwapLandscape,
    DsHybridRatio,
    DsGap,
    Position,
    SideBands,
    SideBandWidth,
    ConsoleHeld,
    TiltControl,
    TiltAngle,
    Multitap,
}

/** One display field whose override changes; a null value follows the system, except for the tilt and the adapter, never null. */
data class DisplayChange(
    val field: DisplayField,
    val old: String?,
    val new: String?,
)

/**
 * What importing a config does: the [overrides] that replace the game's, the [changes] to show, the option keys
 * [skipped] because the local core does not know them, and what the file was made for when it is not this game
 * (each null when it matches). A mismatch only warns.
 */
data class ImportPlan(
    val overrides: GameOverrides,
    val changes: List<OptionChange>,
    val display: List<DisplayChange>,
    val skipped: List<String>,
    val otherSystem: String?,
    val otherCore: String?,
    val otherGame: String?,
)

/**
 * The plan to import [config] onto [target], replacing the game's [current] overrides. An option missing from the
 * [catalog] or with a value it does not allow is skipped. With an empty catalog (the core never ran) nothing can be
 * checked, so every option is kept: the game screen already ignores what the core does not declare.
 */
fun planImport(
    config: GameConfig,
    target: ImportTarget,
    catalog: List<CoreOption>,
    system: Map<String, String>,
    current: GameOverrides,
): ImportPlan {
    val applied = LinkedHashMap<String, String>()
    val skipped = mutableListOf<String>()
    for ((key, value) in config.overrides.options) {
        if (accepted(catalog, key, value)) {
            applied[key] = value
        } else {
            skipped.add(key)
        }
    }
    val multitap = effectiveMultitap(target.system, config.overrides.multitap)
    val overrides = GameOverrides(applied, config.overrides.display, config.overrides.tilt, multitap)
    return ImportPlan(
        overrides = overrides,
        changes = optionChanges(catalog, system, current, overrides),
        display = displayChanges(current, overrides),
        skipped = skipped,
        otherSystem = differing(config.system, target.system),
        otherCore = differing(config.core, target.core),
        otherGame = differing(config.gameKey, target.gameKey, config.gameName),
    )
}

private fun accepted(
    catalog: List<CoreOption>,
    key: String,
    value: String,
): Boolean {
    if (catalog.isEmpty()) {
        return true
    }
    val option = catalog.firstOrNull { it.key == key }
    if (option == null) {
        return false
    }
    return option.allows(value)
}

private fun optionChanges(
    catalog: List<CoreOption>,
    system: Map<String, String>,
    before: GameOverrides,
    after: GameOverrides,
): List<OptionChange> {
    val keys = LinkedHashSet<String>()
    keys.addAll(after.options.keys)
    keys.addAll(before.options.keys)
    val changes = mutableListOf<OptionChange>()
    for (key in keys) {
        val option = catalog.firstOrNull { it.key == key }
        val old = shownValue(option, key, system, before)
        val new = shownValue(option, key, system, after)
        if (old != new) {
            changes.add(OptionChange(key, option?.label ?: key, old, new))
        }
    }
    return changes
}

/** The value in force for [key]: the game's, else the system's, else the core default (null when not known). */
private fun shownValue(
    option: CoreOption?,
    key: String,
    system: Map<String, String>,
    game: GameOverrides,
): String? {
    val own = game.options[key]
    if (own != null) {
        return own
    }
    val shared = system[key]
    if (shared != null) {
        return shared
    }
    return option?.default
}

private fun displayChanges(
    currentGame: GameOverrides,
    importedGame: GameOverrides,
): List<DisplayChange> {
    val before = currentGame.display
    val after = importedGame.display
    val pairs =
        listOf(
            Triple(DisplayField.Filter, before.filter?.id, after.filter?.id),
            Triple(DisplayField.HdMode, before.hdMode?.toString(), after.hdMode?.toString()),
            Triple(DisplayField.HdQuality, before.hdQuality?.id, after.hdQuality?.id),
            Triple(DisplayField.Aspect, before.aspect?.id, after.aspect?.id),
            Triple(DisplayField.IntegerScaling, before.integerScaling?.toString(), after.integerScaling?.toString()),
            Triple(
                DisplayField.DsLayoutPortrait,
                before.ds.portrait.layout
                    ?.id,
                after.ds.portrait.layout
                    ?.id,
            ),
            Triple(
                DisplayField.DsLayoutLandscape,
                before.ds.landscape.layout
                    ?.id,
                after.ds.landscape.layout
                    ?.id,
            ),
            Triple(
                DisplayField.DsSwapPortrait,
                before.ds.portrait.swap
                    ?.toString(),
                after.ds.portrait.swap
                    ?.toString(),
            ),
            Triple(
                DisplayField.DsSwapLandscape,
                before.ds.landscape.swap
                    ?.toString(),
                after.ds.landscape.swap
                    ?.toString(),
            ),
            Triple(DisplayField.DsHybridRatio, before.ds.hybridRatio?.id, after.ds.hybridRatio?.id),
            Triple(DisplayField.DsGap, before.ds.gap?.id, after.ds.gap?.id),
            Triple(DisplayField.Position, before.picturePosition?.id, after.picturePosition?.id),
            Triple(DisplayField.SideBands, before.sideBands?.toString(), after.sideBands?.toString()),
            Triple(DisplayField.SideBandWidth, before.sideBandWidth?.toString(), after.sideBandWidth?.toString()),
            Triple(DisplayField.ConsoleHeld, before.consoleHeld.id, after.consoleHeld.id),
            Triple(DisplayField.TiltControl, currentGame.tilt.control.id, importedGame.tilt.control.id),
            Triple(DisplayField.TiltAngle, currentGame.tilt.angle.toString(), importedGame.tilt.angle.toString()),
            Triple(DisplayField.Multitap, currentGame.multitap.id, importedGame.multitap.id),
        )
    return pairs.filter { it.second != it.third }.map { DisplayChange(it.first, it.second, it.third) }
}

/** The file's [value] when it is not [expected]; [shown] replaces it in the warning when given. */
private fun differing(
    value: String,
    expected: String,
    shown: String = value,
): String? {
    if (value == expected) {
        return null
    }
    return shown
}
