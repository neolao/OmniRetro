package dev.neolao.omniretro

import dev.neolao.omniretro.home.StateContent
import dev.neolao.omniretro.home.StateEntry
import dev.neolao.omniretro.home.StateRow
import dev.neolao.omniretro.state.ListedState
import dev.neolao.omniretro.state.StateKind
import dev.neolao.omniretro.state.StateListing
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun StateKind.entry(): StateEntry =
    when (this) {
        is StateKind.Slot -> StateEntry.entries[number - 1]
        StateKind.Quick -> StateEntry.Quick
        StateKind.Auto -> StateEntry.Auto
    }

fun StateEntry.kind(): StateKind =
    when (this) {
        StateEntry.Slot1 -> StateKind.Slot(1)
        StateEntry.Slot2 -> StateKind.Slot(2)
        StateEntry.Slot3 -> StateKind.Slot(3)
        StateEntry.Slot4 -> StateKind.Slot(4)
        StateEntry.Quick -> StateKind.Quick
        StateEntry.Auto -> StateKind.Auto
    }

/** One row per listed state, in the given order; [formatDate] turns a state's time into its shown text. */
fun stateRows(
    listed: List<ListedState>,
    formatDate: (Long) -> String,
): List<StateRow> = listed.map { StateRow(it.kind.entry(), contentOf(it.listing, formatDate)) }

private fun contentOf(
    listing: StateListing,
    formatDate: (Long) -> String,
): StateContent {
    if (listing is StateListing.Present) {
        return StateContent.Filled(listing.summary.png, formatDate(listing.summary.takenAt))
    }
    if (listing is StateListing.Unreadable) {
        return StateContent.Unreadable
    }
    if (listing is StateListing.OtherCore) {
        return StateContent.OtherCore(listing.coreName)
    }
    return StateContent.Empty
}

fun formatTakenAt(
    epochMillis: Long,
    locale: Locale = Locale.getDefault(),
    zone: TimeZone = TimeZone.getDefault(),
): String {
    val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
    format.timeZone = zone
    return format.format(Date(epochMillis))
}
