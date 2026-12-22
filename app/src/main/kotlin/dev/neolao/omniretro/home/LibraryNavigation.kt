package dev.neolao.omniretro.home

import android.view.KeyEvent
import dev.neolao.omniretro.ui.COVER_RATIO
import dev.neolao.omniretro.ui.WIDE_WINDOW_DP

private const val EXPANDED_WIDTH_DP = 840
private const val PHONE_CARD_DP = 150
private const val MEDIUM_CARD_DP = 170
private const val WIDE_CARD_DP = 190
private const val MIN_CARD_DP = 96
private const val CARD_HEIGHT_SHARE_PERCENT = 60

// The text block under a card cover: a gap, the title on two lines (titleSmall, 20 dp a line) and the system name
// on one (bodySmall, 16 dp a line). GameCards draws it with the same gap and line count.
internal const val CARD_TEXT_GAP_DP = 8
internal const val CARD_TITLE_LINES = 2
private const val CARD_TITLE_LINE_DP = 20
private const val CARD_SYSTEM_LINE_DP = 16
private const val CARD_TEXT_DP = CARD_TEXT_GAP_DP + CARD_TITLE_LINES * CARD_TITLE_LINE_DP + CARD_SYSTEM_LINE_DP

/** The tabs of the library, in the order of the bar and of the L1/R1 switch. */
enum class LibraryTab { Home, Systems, Search, Settings }

/** Where the tabs sit: along the bottom on a compact window, at the start side otherwise. */
enum class NavForm { BOTTOM_BAR, RAIL }

fun navFormFor(widthDp: Int): NavForm {
    if (widthDp < WIDE_WINDOW_DP) {
        return NavForm.BOTTOM_BAR
    }
    return NavForm.RAIL
}

/** The tab [step] places after [current], wrapping at both ends. */
fun tabAfter(
    current: LibraryTab,
    step: Int,
): LibraryTab {
    val count = LibraryTab.entries.size
    return LibraryTab.entries[Math.floorMod(current.ordinal + step, count)]
}

/** -1 for L1 (previous tab), 1 for R1 (next tab), 0 for any other key. */
fun tabStepFor(keyCode: Int): Int =
    when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_L1 -> -1
        KeyEvent.KEYCODE_BUTTON_R1 -> 1
        else -> 0
    }

fun opensGameMenu(keyCode: Int): Boolean = keyCode == KeyEvent.KEYCODE_BUTTON_Y || keyCode == KeyEvent.KEYCODE_MENU

/** What to do with an OK key event on a game: let it through, swallow it, or swallow it and open the game menu. */
enum class OkKeyAction { Pass, Consume, ConsumeAndOpenMenu }

private fun isOkKey(keyCode: Int): Boolean =
    keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == KeyEvent.KEYCODE_ENTER ||
        keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

/**
 * Tells a short press of OK from a hold on a game. Every key-down is swallowed, so the game never shows a pressed look
 * that a hold would leave stuck; the release of a short press passes through and launches the game. The menu opens at
 * the first repeated key-down, while the key is still held; the repeats and the release after it are swallowed.
 * One instance per focusable game.
 */
class OkHold {
    private var pressed = false
    private var held = false

    fun onKey(
        keyCode: Int,
        isDown: Boolean,
        repeatCount: Int,
    ): OkKeyAction {
        if (!isOkKey(keyCode)) {
            return OkKeyAction.Pass
        }
        if (isDown) {
            return onDown(repeatCount)
        }
        return onUp()
    }

    private fun onDown(repeatCount: Int): OkKeyAction {
        if (repeatCount == 0) {
            pressed = true
            held = false
            return OkKeyAction.Consume
        }
        if (!pressed) {
            return OkKeyAction.Pass
        }
        if (held) {
            return OkKeyAction.Consume
        }
        held = true
        return OkKeyAction.ConsumeAndOpenMenu
    }

    private fun onUp(): OkKeyAction {
        val wasHeld = held
        pressed = false
        held = false
        if (wasHeld) {
            return OkKeyAction.Consume
        }
        return OkKeyAction.Pass
    }
}

/**
 * For a menu opened by a hold on OK: swallows the OK repeats and the release that still arrive from that hold, until a
 * fresh press (repeat count 0) shows the user pressed OK again.
 */
class OkReleaseGuard {
    private var swallowing = true

    fun swallows(
        keyCode: Int,
        isDown: Boolean,
        repeatCount: Int,
    ): Boolean {
        if (!isOkKey(keyCode)) {
            return false
        }
        if (isDown && repeatCount == 0) {
            swallowing = false
        }
        return swallowing
    }
}

/** The width in dp of a game card: wider on wider windows, narrow enough for a whole card to fit in [heightDp]. */
fun cardWidthFor(
    widthDp: Int,
    heightDp: Int,
): Int {
    val cardHeightDp = heightDp * CARD_HEIGHT_SHARE_PERCENT / 100
    val coverHeightDp = cardHeightDp - CARD_TEXT_DP
    val widthForHeight = (coverHeightDp * COVER_RATIO).toInt()
    return minOf(cardWidthForWidth(widthDp), maxOf(widthForHeight, MIN_CARD_DP))
}

private fun cardWidthForWidth(widthDp: Int): Int {
    if (widthDp < WIDE_WINDOW_DP) {
        return PHONE_CARD_DP
    }
    if (widthDp < EXPANDED_WIDTH_DP) {
        return MEDIUM_CARD_DP
    }
    return WIDE_CARD_DP
}
