package dev.neolao.omniretro.game

import android.view.KeyEvent
import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Route
import dev.neolao.omniretro.gamepad.gameButtonsOf
import dev.neolao.omniretro.gamepad.keyCodeOf
import dev.neolao.omniretro.gamepad.routeOf
import dev.neolao.omniretro.settings.PadMappings

/** What each pad does with its inputs: a pad with a stored table follows it, any other pad follows [default]. */
class PadRouting(
    private val default: PadMapping,
    private val stored: Map<String, PadMapping>,
) {
    fun routeOf(
        padName: String?,
        keyCode: Int,
    ): Route {
        if (padName.isNullOrBlank()) {
            return routeOf(default, keyCode)
        }
        return routeOf(stored[padName.trim()] ?: default, keyCode)
    }

    /** The two inputs that open pause on this pad model. */
    fun pauseChordFor(padName: String?): Pair<Int, Int>? {
        if (padName.isNullOrBlank()) {
            return default.pauseChord
        }
        return (stored[padName.trim()] ?: default).pauseChord
    }
}

/** The routing of [system], its stored tables read once so that no event reads a file. */
fun padRoutingOf(
    store: PadMappings,
    system: String,
    default: PadMapping,
): PadRouting {
    val tables = store.padNames(system, default).associateWith { store.mapping(system, it, default) }
    return PadRouting(default, tables)
}

/** The route each held gamepad key took when it went down, so its release does what its press did. */
class PressedKeys {
    private val routes = mutableMapOf<Pair<Int, Int>, Route>()

    /** The route of a key going down: [current] for a new press, the first press's route for a [repeat]. */
    fun down(
        deviceId: Int,
        keyCode: Int,
        repeat: Boolean,
        current: Route,
    ): Route {
        val key = deviceId to keyCode
        val first = routes[key]
        if (repeat && first != null) {
            return first
        }
        routes[key] = current
        return current
    }

    /** The route the press had, forgotten now; null when no press was seen. */
    fun up(
        deviceId: Int,
        keyCode: Int,
    ): Route? = routes.remove(deviceId to keyCode)
}

/**
 * Whether an unmapped [keyCode] is swallowed: it is the key the core reads as a button of [system], which the user
 * moved elsewhere, so forwarding it would press that button a second time.
 */
fun swallowsUnmapped(
    system: String,
    keyCode: Int,
): Boolean = keyCode in gameButtonsOf(system).mapNotNull(::keyCodeOf)

/**
 * What [route] does in the current state: outside the running game, Pause, the game buttons and Back go to the screen
 * shown (Back keeps navigating the pause panel whatever role it holds), as an unmapped key does.
 */
fun usableRoute(
    route: Route,
    keyCode: Int,
    running: Boolean,
    forwardsToCore: Boolean,
): Route {
    if (route is Route.Game && !forwardsToCore) {
        return Route.Unmapped
    }
    if (running) {
        return route
    }
    if (route == Route.Pause || keyCode == KeyEvent.KEYCODE_BACK) {
        return Route.Unmapped
    }
    return route
}
