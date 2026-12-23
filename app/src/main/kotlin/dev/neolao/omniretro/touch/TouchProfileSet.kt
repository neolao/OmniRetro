package dev.neolao.omniretro.touch

import dev.neolao.omniretro.library.GameKey
import dev.neolao.omniretro.library.gameKeyOf
import java.net.URLDecoder
import java.net.URLEncoder

private const val VERSION = "v1"
private const val LINE = "\n"
private const val FIELD = "\t"
private const val DEFAULT_LINE = "default"
private const val PROFILE_LINE = "profile"
private const val GAME_LINE = "game"
private const val FIRST_ID = 1
private const val PROFILE_FIELD_COUNT = 4
private const val PROFILE_FIELD_COUNT_WITH_OPACITY = 5
private const val GAME_FIELD_COUNT = 4

/**
 * A named touch layout for one system and one orientation; a null [layout] is the computed default layout and a null
 * [opacity] means the profile has no opacity of its own yet.
 */
data class TouchProfile(
    val id: Int,
    val name: String,
    val layout: CustomLayout?,
    val opacity: Float? = null,
) {
    /** The profile's own opacity, else the [legacy] one set before profiles had their own. */
    fun opacityOr(legacy: Float): Float {
        if (opacity == null) {
            return legacy
        }
        return opacity
    }
}

/** A game's chosen profile, with the game's name for the confirmation shown when the profile is deleted. */
data class GameAssignment(
    val profileId: Int,
    val gameName: String,
)

sealed interface DeleteResult {
    /** The system's default profile stays. */
    data object Refused : DeleteResult

    /** The [set] without the profile; the games that used it now use the default. */
    data class Deleted(
        val set: TouchProfileSet,
    ) : DeleteResult
}

/**
 * The profiles of one system in one orientation: the profiles, the id of the default one and the games' assignments
 * by game key. The default id always names a profile.
 */
data class TouchProfileSet(
    val profiles: List<TouchProfile>,
    val defaultId: Int,
    val assignments: Map<String, GameAssignment> = emptyMap(),
) {
    /** The game's profile when it points to an existing one, else the default. */
    fun resolve(gameKey: String): TouchProfile {
        val assigned = assignments[gameKey]
        if (assigned != null) {
            val profile = profiles.firstOrNull { it.id == assigned.profileId }
            if (profile != null) {
                return profile
            }
        }
        return profiles.first { it.id == defaultId }
    }

    /** Adds a profile, empty or with the layout and opacity of [from]; returns the new set and the new profile. */
    fun create(
        name: String,
        from: TouchProfile?,
        numbered: (Int) -> String,
    ): Pair<TouchProfileSet, TouchProfile> {
        val id = profiles.maxOf { it.id } + 1
        val profile = TouchProfile(id, nameOrDefault(name, numbered(profiles.size + 1)), from?.layout, from?.opacity)
        return copy(profiles = profiles + profile) to profile
    }

    fun rename(
        id: Int,
        name: String,
        numbered: (Int) -> String,
    ): TouchProfileSet = mapProfile(id) { it.copy(name = nameOrDefault(name, numbered(profiles.indexOf(it) + 1))) }

    fun updateLayout(
        id: Int,
        layout: CustomLayout?,
    ): TouchProfileSet = mapProfile(id) { it.copy(layout = layout) }

    fun updateOpacity(
        id: Int,
        opacity: Float,
    ): TouchProfileSet = mapProfile(id) { it.copy(opacity = opacity.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY)) }

    fun setDefault(id: Int): TouchProfileSet {
        if (profiles.none { it.id == id }) {
            return this
        }
        return copy(defaultId = id)
    }

    fun delete(id: Int): DeleteResult {
        if (id == defaultId) {
            return DeleteResult.Refused
        }
        val remaining =
            copy(
                profiles = profiles.filter { it.id != id },
                assignments = assignments.filterValues { it.profileId != id },
            )
        return DeleteResult.Deleted(remaining)
    }

    fun assign(
        gameKey: String,
        gameName: String,
        id: Int,
    ): TouchProfileSet {
        if (profiles.none { it.id == id }) {
            return this
        }
        return copy(assignments = assignments + (gameKey to GameAssignment(id, gameName)))
    }

    /** The names of the games that chose the profile [id]: the library title in [titles], else the stored name. */
    fun gamesUsing(
        id: Int,
        titles: Map<GameKey, String>,
    ): List<String> =
        assignments
            .filterValues { it.profileId == id }
            .map { (keyText, assignment) -> titleOrStoredName(keyText, assignment, titles) }

    private fun titleOrStoredName(
        keyText: String,
        assignment: GameAssignment,
        titles: Map<GameKey, String>,
    ): String {
        val key = gameKeyOf(keyText)
        if (key == null) {
            return assignment.gameName
        }
        return titles[key] ?: assignment.gameName
    }

    /** The same profiles, those whose own layout does not pass [keep] going back to the default placement. */
    fun keepingLayouts(keep: (CustomLayout) -> Boolean): TouchProfileSet =
        copy(
            profiles =
                profiles.map { profile ->
                    val layout = profile.layout
                    if (layout != null && !keep(layout)) {
                        profile.copy(layout = null)
                    } else {
                        profile
                    }
                },
        )

    fun unassign(gameKey: String): TouchProfileSet = copy(assignments = assignments - gameKey)

    private fun mapProfile(
        id: Int,
        change: (TouchProfile) -> TouchProfile,
    ): TouchProfileSet = copy(profiles = profiles.map { if (it.id == id) change(it) else it })

    private fun nameOrDefault(
        name: String,
        fallback: String,
    ): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return fallback
        }
        return trimmed
    }

    companion object {
        /** One profile named [defaultName] holding [layout] (null for the computed default layout). */
        fun initial(
            layout: CustomLayout?,
            defaultName: String,
        ): TouchProfileSet = TouchProfileSet(listOf(TouchProfile(FIRST_ID, defaultName, layout)), FIRST_ID)
    }
}

/**
 * The set as text: the version, the default id, then one line per profile and per game assignment; fields are
 * separated by tabs and the free text of each field is URL-encoded.
 */
fun TouchProfileSet.encode(): String {
    val lines = mutableListOf(VERSION, listOf(DEFAULT_LINE, defaultId).joinToString(FIELD))
    for (profile in profiles) {
        val layout = profile.layout?.encode().orEmpty()
        val opacity = profile.opacity?.toString().orEmpty()
        lines += listOf(PROFILE_LINE, profile.id, escape(profile.name), escape(layout), opacity).joinToString(FIELD)
    }
    for ((key, game) in assignments) {
        lines += listOf(GAME_LINE, escape(key), game.profileId, escape(game.gameName)).joinToString(FIELD)
    }
    return lines.joinToString(LINE)
}

/** The set [encode] wrote for a console with [pad], or null for anything else: no text, another version, a bad line, a default that is missing. */
fun decodeTouchProfileSet(
    text: String?,
    pad: List<TouchControl.Default>,
): TouchProfileSet? {
    if (text.isNullOrEmpty()) {
        return null
    }
    val lines = text.split(LINE)
    if (lines.first() != VERSION) {
        return null
    }
    var defaultId: Int? = null
    val profiles = mutableListOf<TouchProfile>()
    val assignments = mutableMapOf<String, GameAssignment>()
    for (line in lines.drop(1)) {
        val fields = line.split(FIELD)
        when (fields.first()) {
            DEFAULT_LINE -> defaultId = fields.getOrNull(1)?.toIntOrNull()
            PROFILE_LINE -> {
                val profile = decodeProfile(fields, pad)
                if (profile == null) {
                    return null
                }
                profiles += profile
            }
            GAME_LINE -> {
                val game = decodeGame(fields)
                if (game == null) {
                    return null
                }
                assignments[game.first] = game.second
            }
            else -> return null
        }
    }
    if (defaultId == null || profiles.none { it.id == defaultId }) {
        return null
    }
    if (profiles.map { it.id }.distinct().size != profiles.size) {
        return null
    }
    return TouchProfileSet(profiles, defaultId, assignments)
}

private fun decodeProfile(
    fields: List<String>,
    pad: List<TouchControl.Default>,
): TouchProfile? {
    if (fields.size != PROFILE_FIELD_COUNT && fields.size != PROFILE_FIELD_COUNT_WITH_OPACITY) {
        return null
    }
    val id = fields[1].toIntOrNull()
    if (id == null) {
        return null
    }
    val name = unescapeOrNull(fields[2])
    val layoutText = unescapeOrNull(fields[3])
    if (name == null || layoutText == null) {
        return null
    }
    val opacity = decodeOpacity(fields.getOrNull(PROFILE_FIELD_COUNT))
    if (layoutText.isEmpty()) {
        return TouchProfile(id, name, null, opacity)
    }
    val layout = decodeCustomLayout(layoutText, pad)
    if (layout == null) {
        return null
    }
    return TouchProfile(id, name, layout, opacity)
}

/** The opacity clamped to its range, or null for a missing or malformed value. */
private fun decodeOpacity(text: String?): Float? {
    val value = text?.toFloatOrNull()
    if (value == null || value.isNaN()) {
        return null
    }
    return value.coerceIn(MIN_TOUCH_OPACITY, MAX_TOUCH_OPACITY)
}

private fun decodeGame(fields: List<String>): Pair<String, GameAssignment>? {
    if (fields.size != GAME_FIELD_COUNT) {
        return null
    }
    val id = fields[2].toIntOrNull()
    if (id == null) {
        return null
    }
    val key = unescapeOrNull(fields[1])
    val title = unescapeOrNull(fields[3])
    if (key == null || title == null) {
        return null
    }
    return key to GameAssignment(id, title)
}

private fun escape(text: String): String = URLEncoder.encode(text, Charsets.UTF_8.name())

/** The text [escape] wrote, or null for a malformed escape. */
private fun unescapeOrNull(text: String): String? =
    try {
        URLDecoder.decode(text, Charsets.UTF_8.name())
    } catch (_: IllegalArgumentException) {
        null
    }
