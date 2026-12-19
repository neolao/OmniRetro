package dev.neolao.omniretro.external

private const val VIEW_ACTION = "android.intent.action.VIEW"

/** How an emulator receives the link of the game's document. */
sealed interface GameLink {
    data object Data : GameLink

    /** String extra [name]. */
    data class Extra(
        val name: String,
    ) : GameLink
}

/** One installable package of an emulator and the class of its activity that opens a game. */
data class ExternalApp(
    val packageName: String,
    val activityClass: String,
)

/** An emulator app OmniRetro can hand a game to, taken from ES-DE's Android launch rules. */
data class ExternalEmulator(
    val id: String,
    val label: String,
    val apps: List<ExternalApp>,
    val action: String?,
    val link: GameLink,
    val booleanExtras: Map<String, Boolean>,
    val systems: Set<String>,
)

private fun appsOf(
    activity: String,
    vararg packages: String,
): List<ExternalApp> = packages.map { ExternalApp(it, activity) }

private fun pizzaBoy(vararg packages: String): List<ExternalApp> = packages.map { ExternalApp(it, "$it.MainActivity") }

private fun viewing(
    id: String,
    label: String,
    apps: List<ExternalApp>,
    vararg systems: String,
) = ExternalEmulator(id, label, apps, VIEW_ACTION, GameLink.Data, emptyMap(), systems.toSet())

private fun withExtra(
    id: String,
    label: String,
    apps: List<ExternalApp>,
    extra: String,
    vararg systems: String,
) = ExternalEmulator(id, label, apps, null, GameLink.Extra(extra), emptyMap(), systems.toSet())

val EXTERNAL_EMULATORS: List<ExternalEmulator> =
    listOf(
        viewing(
            "myoldboy",
            "My OldBoy!",
            appsOf("com.fastemulator.gbc.EmulatorActivity", "com.fastemulator.gbc"),
            "gb",
            "gbc",
        ),
        withExtra(
            "pizzaboygbc",
            "Pizza Boy GBC",
            pizzaBoy("it.dbtecno.pizzaboypro", "it.dbtecno.pizzaboy"),
            "rom_uri",
            "gb",
            "gbc",
        ),
        viewing("myboy", "My Boy!", appsOf("com.fastemulator.gba.EmulatorActivity", "com.fastemulator.gba"), "gba"),
        withExtra(
            "pizzaboygba",
            "Pizza Boy GBA",
            pizzaBoy("it.dbtecno.pizzaboygbapro", "it.dbtecno.pizzaboygba"),
            "rom_uri",
            "gba",
        ),
        ExternalEmulator(
            "melonds",
            "melonDS",
            listOf(ExternalApp("me.magnum.melonds", "me.magnum.melonds.ui.emulator.EmulatorActivity")),
            "me.magnum.melonds.LAUNCH_ROM",
            GameLink.Extra("uri"),
            emptyMap(),
            setOf("nds"),
        ),
        viewing("drastic", "DraStic", appsOf("com.dsemu.drastic.DraSticActivity", "com.dsemu.drastic"), "nds"),
        viewing(
            "m64plusfz",
            "M64Plus FZ",
            appsOf(
                "paulscode.android.mupen64plusae.SplashActivity",
                "org.mupen64plusae.v3.fzurita",
                "org.mupen64plusae.v3.fzurita.pro",
                "org.mupen64plusae.v3.fzurita.amazon",
            ),
            "n64",
        ),
        ExternalEmulator(
            "duckstation",
            "DuckStation",
            appsOf("com.github.stenzek.duckstation.EmulationActivity", "com.github.stenzek.duckstation"),
            null,
            GameLink.Extra("bootPath"),
            mapOf("resumeState" to false),
            setOf("psx"),
        ),
        viewing(
            "ppsspp",
            "PPSSPP",
            appsOf("org.ppsspp.ppsspp.PpssppActivity", "org.ppsspp.ppsspp", "org.ppsspp.ppssppgold"),
            "psp",
        ),
        withExtra(
            "pizzaboysc",
            "Pizza Boy SC",
            pizzaBoy("it.dbtecno.pizzaboyscpro", "it.dbtecno.pizzaboyscbasic"),
            "rom_uri",
            "md",
            "sms",
            "gg",
            "segacd",
        ),
        viewing("snes9xexplus", "Snes9x EX+", appsOf("com.imagine.BaseActivity", "com.explusalpha.Snes9xPlus"), "snes"),
    )

private val EMULATOR_BY_ID: Map<String, ExternalEmulator> = EXTERNAL_EMULATORS.associateBy { it.id }

fun emulatorsFor(system: String): List<ExternalEmulator> = EXTERNAL_EMULATORS.filter { system in it.systems }

/** First of [emulator]'s apps in [installed]; null = none installed. */
fun installedAppOf(
    emulator: ExternalEmulator,
    installed: Set<String>,
): ExternalApp? = emulator.apps.firstOrNull { it.packageName in installed }

/** The emulators the user can choose for [system]: known and installed. */
fun offeredEmulators(
    system: String,
    installed: Set<String>,
): List<ExternalEmulator> = emulatorsFor(system).filter { installedAppOf(it, installed) != null }

/** What a game of a system opens in: the built-in core, an installed emulator, or a chosen one not installed. */
sealed interface ExternalChoice {
    data object BuiltIn : ExternalChoice

    data class Launch(
        val emulator: ExternalEmulator,
        val app: ExternalApp,
    ) : ExternalChoice

    /** The chosen emulator is no longer installed. */
    data class Missing(
        val emulator: ExternalEmulator,
    ) : ExternalChoice
}

/** The choice for [system] from its [storedId]; a missing, unknown or foreign id means the built-in core. */
fun externalChoiceOf(
    system: String,
    storedId: String?,
    installed: Set<String>,
): ExternalChoice {
    if (storedId == null) {
        return ExternalChoice.BuiltIn
    }
    val emulator = EMULATOR_BY_ID[storedId]
    if (emulator == null || system !in emulator.systems) {
        return ExternalChoice.BuiltIn
    }
    val app = installedAppOf(emulator, installed)
    if (app == null) {
        return ExternalChoice.Missing(emulator)
    }
    return ExternalChoice.Launch(emulator, app)
}

/** The intent to start an emulator with: no Android type, so it is checked on the JVM. */
data class ExternalLaunch(
    val packageName: String,
    val activityClass: String,
    val action: String?,
    val documentUri: String,
    val link: GameLink,
    val booleanExtras: Map<String, Boolean>,
)

fun externalLaunchOf(
    choice: ExternalChoice.Launch,
    documentUri: String,
): ExternalLaunch =
    ExternalLaunch(
        choice.app.packageName,
        choice.app.activityClass,
        choice.emulator.action,
        documentUri,
        choice.emulator.link,
        choice.emulator.booleanExtras,
    )
