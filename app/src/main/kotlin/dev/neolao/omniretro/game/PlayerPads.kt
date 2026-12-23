package dev.neolao.omniretro.game

/** What a [PlayerPads.sync] changed: the 1-based [lostPlayers] whose pad left, and whether a held port changed. */
data class PadsChange(
    val lostPlayers: List<Int>,
    val portChanged: Boolean,
)

/**
 * The numbered pads connected now. A pad plays as the player of its rank among them, by controller number, so the
 * remaining pad becomes player 1 when the first one leaves; a pad beyond the [players] of the system has no port.
 */
class PlayerPads(
    private var players: Int,
) {
    private val numbers = mutableMapOf<Int, Int>()

    /**
     * Replaces the connected pads by [devices] (device id to controller number; a number of 0 or less is no player's
     * pad). Tells which players' pads left and whether a pad that had a port lost it or got another one, which
     * leaves input held on the old port.
     */
    fun sync(devices: Map<Int, Int>): PadsChange {
        val before = numbers.keys.associateWith { portOf(it) }
        numbers.clear()
        for ((deviceId, controllerNumber) in devices) {
            if (controllerNumber > 0) {
                numbers[deviceId] = controllerNumber
            }
        }
        val lostPlayers =
            before
                .filter { (deviceId, port) -> port != null && deviceId !in devices }
                .map { (_, port) -> port!! + 1 }
                .sorted()
        return PadsChange(lostPlayers, portsChangedSince(before))
    }

    /** Takes [count] players from now on; true when a pad that had a port lost it. */
    fun changePlayers(count: Int): Boolean {
        val before = numbers.keys.associateWith { portOf(it) }
        players = count
        return portsChangedSince(before)
    }

    private fun portsChangedSince(before: Map<Int, Int?>): Boolean =
        before.any { (deviceId, port) -> port != null && port != portOf(deviceId) }

    /** The core port of the device, null when it is no numbered pad or ranks beyond the players of the system. */
    fun portOf(deviceId: Int): Int? {
        val number = numbers[deviceId]
        if (number == null) {
            return null
        }
        val port = numbers.values.count { it < number }
        if (port >= players) {
            return null
        }
        return port
    }

    /** The device id of the pad that plays [port], null when no pad does. */
    fun deviceOf(port: Int): Int? = numbers.keys.firstOrNull { portOf(it) == port }
}
