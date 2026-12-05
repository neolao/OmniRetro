package dev.neolao.omniretro.settings

/** When the in-game save is written. */
enum class SaveWrite(
    val id: String,
) {
    LEAVING("leaving"),
    CLOSING("closing"),
    PERIODIC("periodic"),
}

/** How often a periodic write happens. */
enum class SaveInterval(
    val id: String,
    val minutes: Int,
) {
    M1("1", 1),
    M5("5", 5),
    M10("10", 10),
}

/** What may trigger a write: the screen being left, the screen finishing, or the periodic timer. */
enum class SaveEvent { LEAVE, FINISH, TICK }

/** The choice stored as [id]; writing on leaving the screen for a missing or unknown one. */
fun saveWriteOf(id: String?): SaveWrite = SaveWrite.entries.firstOrNull { it.id == id } ?: SaveWrite.LEAVING

/** The interval stored as [id]; five minutes for a missing or unknown one. */
fun saveIntervalOf(id: String?): SaveInterval = SaveInterval.entries.firstOrNull { it.id == id } ?: SaveInterval.M5

/** Whether [choice] writes the save on [event]. */
fun writesOn(
    choice: SaveWrite,
    event: SaveEvent,
): Boolean {
    if (event == SaveEvent.FINISH) {
        return true
    }
    if (event == SaveEvent.LEAVE) {
        return choice != SaveWrite.CLOSING
    }
    return choice == SaveWrite.PERIODIC
}

/** The delay between two periodic writes, or null when [choice] has none. */
fun tickMillis(
    choice: SaveWrite,
    interval: SaveInterval,
): Long? {
    if (choice != SaveWrite.PERIODIC) {
        return null
    }
    return interval.minutes * 60_000L
}
