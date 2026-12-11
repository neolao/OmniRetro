package dev.neolao.omniretro.gamepad

/** What choosing a row of the gamepad screen opens first. */
enum class RowOpens { Capture, Choice }

/** A role that may be none asks "assign or none" before it waits for a button. */
fun rowOpens(role: Role): RowOpens {
    if (role.mayBeNone()) {
        return RowOpens.Choice
    }
    return RowOpens.Capture
}
