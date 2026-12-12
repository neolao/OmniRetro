package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.gameSizeOf
import dev.neolao.omniretro.touch.verticalPadId

/** How a WonderSwan game is held; [id] is what is stored, so it must never change. */
enum class ConsoleHeld(
    val id: String,
) {
    HORIZONTALLY("horizontally"),
    VERTICALLY("vertically"),
    ;

    companion object {
        /** The way stored as [id]; horizontally for a missing or unknown id. */
        fun fromId(id: String?): ConsoleHeld = entries.firstOrNull { it.id == id } ?: HORIZONTALLY
    }
}

/**
 * What the way a WonderSwan game is held means for the app: the core options it owns (ADR 031), the picture size,
 * whether the picture is kept clear of the touch pad, and the id of the touch pad (see [dev.neolao.omniretro.touch.padOf]).
 */
data class WonderSwanView(
    val coreOptions: Map<String, String>,
    val gameSize: GameSize,
    val padId: String,
    val keepClear: Boolean,
)

private const val ROTATE_DISPLAY_KEY = "wswan_rotate_display"
private const val ROTATE_KEYMAP_KEY = "wswan_rotate_keymap"
private val WONDERSWAN_SYSTEMS = setOf("ws", "wsc")

/** The view of a [system] game held [held]; null for any system but the WonderSwan and the WonderSwan Color. */
fun wonderSwanView(
    system: String,
    held: ConsoleHeld,
): WonderSwanView? {
    if (system !in WONDERSWAN_SYSTEMS) {
        return null
    }
    val size = gameSizeOf(system)
    if (size == null) {
        return null
    }
    if (held == ConsoleHeld.VERTICALLY) {
        return WonderSwanView(
            // The keymap option says "enabled" for the portrait mapping and "disabled" for the landscape one.
            coreOptions = mapOf(ROTATE_DISPLAY_KEY to "portrait", ROTATE_KEYMAP_KEY to "enabled"),
            gameSize = GameSize(size.height, size.width),
            padId = verticalPadId(system),
            // The vertical picture is tall: in portrait it shrinks to leave room for the controls below it.
            keepClear = true,
        )
    }
    return WonderSwanView(
        coreOptions = mapOf(ROTATE_DISPLAY_KEY to "landscape", ROTATE_KEYMAP_KEY to "disabled"),
        gameSize = size,
        padId = system,
        keepClear = false,
    )
}

/** The options to tell the running core to go from the view [from] (null before any was sent) to [to]. */
fun wonderSwanOptionChanges(
    from: WonderSwanView?,
    to: WonderSwanView,
): Map<String, String> {
    if (from == null) {
        return to.coreOptions
    }
    return to.coreOptions.filter { (key, value) -> from.coreOptions[key] != value }
}
