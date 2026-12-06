package dev.neolao.omniretro.update

private val VERSION_PATTERN = Regex("""v?(\d+)\.(\d+)\.(\d+)""")

/** A final release number: major.minor.patch. */
data class Version(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<Version> {
    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor, Version::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        /** The version of `vX.Y.Z` or `X.Y.Z`; null for anything else, a pre-release suffix included. */
        fun parse(text: String): Version? {
            val match = VERSION_PATTERN.matchEntire(text)
            if (match == null) {
                return null
            }
            val parts = match.groupValues.drop(1).map { it.toIntOrNull() }
            if (parts.any { it == null }) {
                return null
            }
            return Version(parts[0]!!, parts[1]!!, parts[2]!!)
        }
    }
}
