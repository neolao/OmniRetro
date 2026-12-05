package dev.neolao.omniretro.touch

/** One line of the profile dialog: [checked] is the profile in use, [isDefault] the system's default one. */
data class ProfileOption(
    val id: Int,
    val name: String,
    val checked: Boolean,
    val isDefault: Boolean,
) {
    /** The system's default profile always stays. */
    val deletable: Boolean get() = !isDefault
}

fun profileOptions(
    profiles: List<TouchProfile>,
    defaultId: Int,
    usedId: Int,
): List<ProfileOption> = profiles.map { ProfileOption(it.id, it.name, it.id == usedId, it.id == defaultId) }

/** "Profile N" for the first N above the profile count that no profile already has. */
fun newProfileName(profiles: List<TouchProfile>): String {
    val names = profiles.map { it.name }
    var number = profiles.size + 1
    while ("Profile $number" in names) {
        number++
    }
    return "Profile $number"
}

/** The game names sorted, without repeats, at most [limit] of them then "and N more"; empty for none. */
fun gamesText(
    names: List<String>,
    limit: Int,
): String {
    val sorted = names.distinct().sorted()
    val shown = sorted.take(limit).joinToString(", ")
    val left = sorted.size - limit
    if (left > 0) {
        return "$shown and $left more"
    }
    return shown
}
