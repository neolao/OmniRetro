package dev.neolao.omniretro.touch

import java.net.URLDecoder
import java.net.URLEncoder

private const val VERSION = "v1"
private const val LINE = "\n"
private const val FIELD = "\t"
private const val DEFAULT_LINE = "default"
private const val PROFILE_LINE = "profile"
private const val GAME_LINE = "game"
private const val DEFAULT_NAME = "Default"
private const val FIRST_ID = 1
private const val PROFILE_FIELD_COUNT = 4
private const val GAME_FIELD_COUNT = 4

/** A named touch layout for one system and one orientation; a null [layout] is the computed default layout. */
data class TouchProfile(
    val id: Int,
    val name: String,
    val layout: CustomLayout?,
)

/** A game's chosen profile, with the game's name for the confirmation shown when the profile is deleted. */
data class GameAssignment(
    val profileId: Int,
    val gameName: String,
)

sealed interface DeleteResult {
    /** The system's default profile stays. */
    data object Refused : DeleteResult

    /** The [set] without the profile; [games] are the names of the games that used it and now use the default. */
    data class Deleted(
        val set: TouchProfileSet,
        val games: List<String>,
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

    /** Adds a profile, empty or with the layout of [from]; returns the new set and the new profile. */
    fun create(
        name: String,
        from: TouchProfile?,
    ): Pair<TouchProfileSet, TouchProfile> {
        val id = profiles.maxOf { it.id } + 1
        val profile = TouchProfile(id, nameOrDefault(name, profiles.size + 1), from?.layout)
        return copy(profiles = profiles + profile) to profile
    }

    fun rename(
        id: Int,
        name: String,
    ): TouchProfileSet = mapProfile(id) { it.copy(name = nameOrDefault(name, profiles.indexOf(it) + 1)) }

    fun updateLayout(
        id: Int,
        layout: CustomLayout?,
    ): TouchProfileSet = mapProfile(id) { it.copy(layout = layout) }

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
        val used = assignments.filterValues { it.profileId == id }
        val remaining = copy(profiles = profiles.filter { it.id != id }, assignments = assignments - used.keys)
        return DeleteResult.Deleted(remaining, used.values.map { it.gameName })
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

    /** The names of the games that chose the profile [id]. */
    fun gamesUsing(id: Int): List<String> = assignments.values.filter { it.profileId == id }.map { it.gameName }

    fun unassign(gameKey: String): TouchProfileSet = copy(assignments = assignments - gameKey)

    private fun mapProfile(
        id: Int,
        change: (TouchProfile) -> TouchProfile,
    ): TouchProfileSet = copy(profiles = profiles.map { if (it.id == id) change(it) else it })

    private fun nameOrDefault(
        name: String,
        number: Int,
    ): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return "Profile $number"
        }
        return trimmed
    }

    companion object {
        /** One "Default" profile holding [layout] (null for the computed default layout). */
        fun initial(layout: CustomLayout?): TouchProfileSet =
            TouchProfileSet(listOf(TouchProfile(FIRST_ID, DEFAULT_NAME, layout)), FIRST_ID)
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
        lines += listOf(PROFILE_LINE, profile.id, escape(profile.name), escape(layout)).joinToString(FIELD)
    }
    for ((key, game) in assignments) {
        lines += listOf(GAME_LINE, escape(key), game.profileId, escape(game.gameName)).joinToString(FIELD)
    }
    return lines.joinToString(LINE)
}

/** The set [encode] wrote, or null for anything else: no text, another version, a bad line, a default that is missing. */
fun decodeTouchProfileSet(text: String?): TouchProfileSet? {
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
            PROFILE_LINE -> profiles += decodeProfile(fields) ?: return null
            GAME_LINE -> {
                val game = decodeGame(fields) ?: return null
                assignments[game.first] = game.second
            }
            else -> return null
        }
    }
    if (profiles.none { it.id == defaultId } || profiles.map { it.id }.distinct().size != profiles.size) {
        return null
    }
    return TouchProfileSet(profiles, defaultId ?: return null, assignments)
}

private fun decodeProfile(fields: List<String>): TouchProfile? {
    if (fields.size != PROFILE_FIELD_COUNT) {
        return null
    }
    val id = fields[1].toIntOrNull() ?: return null
    val layoutText = unescape(fields[3])
    if (layoutText.isEmpty()) {
        return TouchProfile(id, unescape(fields[2]), null)
    }
    val layout = decodeCustomLayout(layoutText) ?: return null
    return TouchProfile(id, unescape(fields[2]), layout)
}

private fun decodeGame(fields: List<String>): Pair<String, GameAssignment>? {
    if (fields.size != GAME_FIELD_COUNT) {
        return null
    }
    val id = fields[2].toIntOrNull() ?: return null
    return unescape(fields[1]) to GameAssignment(id, unescape(fields[3]))
}

private fun escape(text: String): String = URLEncoder.encode(text, Charsets.UTF_8)

private fun unescape(text: String): String = URLDecoder.decode(text, Charsets.UTF_8)
