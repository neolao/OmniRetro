package dev.neolao.omniretro.settings

/** Which palette the menus use: a fixed one, or the phone's. */
enum class ThemeChoice(
    val id: String,
) {
    LIGHT("light"),
    DARK("dark"),
    AUTOMATIC("automatic"),
}

/** The theme stored as [id]; automatic for a missing or unknown one. */
fun themeChoiceOf(id: String?): ThemeChoice = ThemeChoice.entries.firstOrNull { it.id == id } ?: ThemeChoice.AUTOMATIC

/** Whether [choice] gives the dark palette, [systemIsDark] being the phone's dark mode. */
fun isDarkTheme(
    choice: ThemeChoice,
    systemIsDark: Boolean,
): Boolean =
    when (choice) {
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
        ThemeChoice.AUTOMATIC -> systemIsDark
    }
