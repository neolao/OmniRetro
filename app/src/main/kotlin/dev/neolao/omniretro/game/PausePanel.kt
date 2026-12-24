package dev.neolao.omniretro.game

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.settings.ChoiceDialog
import dev.neolao.omniretro.settings.DisplayControls
import dev.neolao.omniretro.state.STATE_SLOT_COUNT
import dev.neolao.omniretro.state.StateListing
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.BusySpinner
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.busySemantics
import dev.neolao.omniretro.ui.focusRing
import dev.neolao.omniretro.ui.idleOnly
import dev.neolao.omniretro.ui.startFocus
import dev.neolao.omniretro.ui.systemName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

// Lighter than the menu scrim: the picture shows through so a filter can be judged.
private const val DISPLAY_SCRIM_ALPHA = 0.4f
private val MENU_WIDTH = 360.dp
private val PAGE_WIDTH = 480.dp
private val WIDE_PAGE_WIDTH = 640.dp
private val GROUP_GAP = 16.dp
private val ENTRY_GAP = 8.dp
private val PICTURE_HEIGHT = 80.dp
private val SLOT_HEIGHT = 150.dp
private const val SLOTS_PER_ROW = 2

/**
 * What the pause panel shows and does. [quick] is the quick save as stored, null while it is being read;
 * [statesAvailable] is false without a save folder; [error] is what the last action did wrong;
 * [work] is the action running, whose entry shows busy while the ones needing the idle core are disabled;
 * [gameTitle] and [system] head the menu; [display] is the picture setting of the game's system, drawn for its
 * [screen] and [gameSize].
 */
class PauseActions(
    val quick: StateListing?,
    val statesAvailable: Boolean,
    val error: String?,
    val work: PauseWork?,
    val gameTitle: String,
    val system: String,
    val loadSlots: suspend () -> List<StateListing>?,
    val onResume: () -> Unit,
    val fastForward: FastForward,
    val onFastForward: () -> Unit,
    /** Whether a Nintendo DS game draws one screen, so the other can be switched to. */
    val oneScreen: Boolean,
    val onSwitchScreen: () -> Unit,
    /** The discs of the game when the core reports two or more, else empty. */
    val discs: List<DiscChoice>,
    /** The index of the disc in the drive, read when the panel opened. */
    val currentDisc: Int,
    val onChangeDisc: (Int) -> Unit,
    val onQuickSave: () -> Unit,
    val onQuickLoad: () -> Unit,
    val onSaveSlot: (Int) -> Unit,
    val onLoadSlot: (Int) -> Unit,
    val display: DisplaySettings,
    val hdCapable: Boolean,
    val screen: ScreenKind,
    val gameSize: GameSize,
    val onDisplayChange: (DisplaySettings) -> Unit,
    val gameOptions: GameOptionsActions,
    val onResetGameOptions: () -> Unit,
    val touchEdit: TouchEditSetup,
    /** The touch profiles of the game; null when the touch controls are not shown. */
    val profiles: ProfileActions?,
    val onTouchEditing: (Boolean) -> Unit,
    /** Whether the tilt drives this game under the touch controls, so it can be set to the way the phone is held. */
    val canRecalibrateTilt: Boolean,
    val onRecalibrateTilt: () -> Unit,
    val onRestart: () -> Unit,
    val onQuit: () -> Unit,
    /** A television has no touch controls to set. */
    val television: Boolean,
)

@Composable
fun PausePanel(actions: PauseActions) {
    var screen by remember { mutableStateOf<PauseScreen>(PauseScreen.Menu) }
    var slots by remember { mutableStateOf<List<StateListing>?>(null) }
    var editor by remember { mutableStateOf(actions.touchEdit.newEditor()) }
    var choosingDisc by remember { mutableStateOf(false) }

    fun goBack() {
        val back = screen.back(touchEditDirty = editor.dirty)
        if (back is PauseBack.Show) {
            screen = back.screen
        } else {
            actions.onResume()
        }
    }
    BackHandler { goBack() }
    if (screen == PauseScreen.TouchEdit || screen == PauseScreen.ConfirmDiscard) {
        DisposableEffect(Unit) {
            actions.onTouchEditing(true)
            onDispose { actions.onTouchEditing(false) }
        }
        TouchEditScreen(
            editor,
            actions.touchEdit.system,
            actions.touchEdit.actions,
            actions.touchEdit.vibrate,
            onChange = { editor = it },
            onCancel = { goBack() },
            onDone = {
                val edit = actions.touchEdit
                edit.onSave(edit.profileId, editor.landscape, editor.layoutChange, editor.opacity)
                screen = PauseScreen.Menu
            },
        )
        if (screen == PauseScreen.ConfirmDiscard) {
            DiscardDialog(
                onDiscard = { screen = PauseScreen.Menu },
                onKeepEditing = { screen = PauseScreen.TouchEdit },
                onBack = { goBack() },
            )
        }
        return
    }
    var scrim = MaterialTheme.colorScheme.scrim
    if (screen == PauseScreen.Display || screen == PauseScreen.GameOptions) {
        scrim = scrim.copy(alpha = DISPLAY_SCRIM_ALPHA)
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(scrim)
            .verticalScroll(rememberScrollState())
            // Room inside the scroll area for the focus ring and halo drawn outside each element.
            .padding(FOCUS_RING_ROOM),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        actions.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp)) }
        val current = screen
        when (current) {
            PauseScreen.Menu ->
                Menu(actions) { entry ->
                    when (entry) {
                        PauseEntry.Resume -> actions.onResume()
                        PauseEntry.FastForward -> actions.onFastForward()
                        PauseEntry.QuickSave -> actions.onQuickSave()
                        PauseEntry.QuickLoad -> actions.onQuickLoad()
                        PauseEntry.SaveSlot -> screen = PauseScreen.Grid(SlotMode.Save)
                        PauseEntry.LoadSlot -> screen = PauseScreen.Grid(SlotMode.Load)
                        PauseEntry.SwitchScreen -> actions.onSwitchScreen()
                        PauseEntry.ChangeDisc -> choosingDisc = true
                        PauseEntry.Display -> screen = PauseScreen.Display
                        PauseEntry.GameOptions -> screen = PauseScreen.GameOptions
                        PauseEntry.TouchControls -> {
                            editor = actions.touchEdit.newEditor()
                            screen = PauseScreen.TouchEdit
                        }
                        PauseEntry.TouchProfile -> screen = PauseScreen.Profiles
                        PauseEntry.RecalibrateTilt -> actions.onRecalibrateTilt()
                        PauseEntry.Restart -> screen = PauseScreen.ConfirmRestart
                        PauseEntry.Quit -> actions.onQuit()
                    }
                }
            PauseScreen.Display -> DisplayScreen(actions, onBack = { goBack() })
            PauseScreen.GameOptions ->
                GameOptionsScreen(
                    actions.gameOptions,
                    onReset = { screen = PauseScreen.ConfirmResetOptions },
                    onBack = { goBack() },
                )
            PauseScreen.ConfirmResetOptions ->
                ConfirmPage(
                    title = stringResource(R.string.game_options_reset_title),
                    message = stringResource(R.string.game_options_reset_message),
                    confirm = stringResource(R.string.game_options_reset_confirm),
                    confirmKind = ButtonKind.Destructive,
                    onCancel = { screen = PauseScreen.GameOptions },
                    onConfirm = {
                        actions.onResetGameOptions()
                        screen = PauseScreen.GameOptions
                    },
                )
            PauseScreen.Profiles -> {
                val profiles = actions.profiles
                if (profiles != null) {
                    ProfilesDialog(profiles, onClose = { screen = PauseScreen.Menu })
                }
            }
            PauseScreen.ConfirmRestart ->
                ConfirmPage(
                    title = stringResource(R.string.pause_restart_title),
                    message = stringResource(R.string.pause_restart_message),
                    confirm = stringResource(R.string.pause_restart),
                    confirmKind = ButtonKind.Destructive,
                    availability = availability(PauseEntry.Restart, actions.work),
                    onCancel = { screen = PauseScreen.Menu },
                    onConfirm = actions.onRestart,
                )
            is PauseScreen.Grid -> {
                LaunchedEffect(Unit) { slots = actions.loadSlots().orEmpty() }
                Grid(current.mode, slots, actions.work, onBack = { goBack() }) { number ->
                    pick(current.mode, number, slots, actions) { screen = it }
                }
            }
            is PauseScreen.Confirm -> Confirmation(current, slots, actions) { screen = PauseScreen.Grid(current.mode) }
            PauseScreen.TouchEdit, PauseScreen.ConfirmDiscard -> Unit
        }
    }
    if (choosingDisc) {
        DiscDialog(actions, onClose = { choosingDisc = false })
    }
}

@Composable
private fun DiscDialog(
    actions: PauseActions,
    onClose: () -> Unit,
) {
    val labels =
        actions.discs.map { disc ->
            val name = disc.name
            if (name == null) {
                stringResource(R.string.pause_disc, disc.number)
            } else {
                stringResource(R.string.pause_disc_named, disc.number, name)
            }
        }
    ChoiceDialog(
        title = stringResource(R.string.pause_change_disc_title),
        labels = labels,
        selected = actions.currentDisc,
        onPick = { index ->
            onClose()
            if (index != actions.currentDisc) {
                actions.onChangeDisc(index)
            }
        },
        onDismiss = onClose,
    )
}

private fun pick(
    mode: SlotMode,
    number: Int,
    slots: List<StateListing>?,
    actions: PauseActions,
    show: (PauseScreen) -> Unit,
) {
    val occupied = isOccupied(slots?.getOrNull(number - 1))
    if (mode.asksConfirmation(occupied)) {
        show(PauseScreen.Confirm(mode, number))
        return
    }
    // Only a save goes on without confirmation: a load always asks.
    actions.onSaveSlot(number)
}

/** A page of the pause panel: a card on the surface colour with its [title] and a back arrow above [content]. */
@Composable
internal fun PausePage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = PAGE_WIDTH,
    contentModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(bottom = 12.dp),
    ) {
        ScreenHeader(title, onBack = onBack)
        Column(contentModifier.padding(horizontal = 12.dp), content = content)
    }
}

@Composable
private fun Menu(
    actions: PauseActions,
    onEntry: (PauseEntry) -> Unit,
) {
    val first = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val watchFocus = Modifier.onFocusChanged { focused = it.hasFocus }
    val resumeReady = availability(PauseEntry.Resume, actions.work) == EntryAvailability.Ready
    // Resume cannot take the focus while an action runs: it gets it at the end, unless another entry has it.
    LaunchedEffect(resumeReady) {
        if (resumeReady && !focused) {
            first.requestFocus()
        }
    }
    val groups =
        pauseGroups(
            hasProfiles = actions.profiles != null,
            oneScreen = actions.oneScreen,
            discCount = actions.discs.size,
            canRecalibrateTilt = actions.canRecalibrateTilt,
            touchControls = !actions.television,
        )
    val columns = windowColumns(groups.size)
    MenuTitle(actions.gameTitle, actions.system)
    if (columns == 1) {
        Column(
            watchFocus.widthIn(max = MENU_WIDTH).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GROUP_GAP),
        ) {
            for (group in groups) {
                MenuGroup(group, actions, first, onEntry)
            }
        }
        return
    }
    Row(watchFocus.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GROUP_GAP)) {
        for (group in groups) {
            MenuGroup(group, actions, first, onEntry, Modifier.weight(1f))
        }
    }
}

@Composable
private fun windowColumns(groupCount: Int): Int {
    val configuration = LocalConfiguration.current
    return pauseColumns(configuration.screenWidthDp.toFloat(), configuration.screenHeightDp.toFloat(), groupCount)
}

@Composable
private fun MenuTitle(
    gameTitle: String,
    system: String,
) {
    Column(Modifier.padding(bottom = ENTRY_GAP), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(gameTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
        Text(
            systemName(system),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun MenuGroup(
    entries: List<PauseEntry>,
    actions: PauseActions,
    first: FocusRequester,
    onEntry: (PauseEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(ENTRY_GAP)) {
        for (entry in entries) {
            var focus: Modifier = Modifier
            if (entry == PauseEntry.Resume) {
                focus = Modifier.focusRequester(first)
            }
            val entryState = availability(entry, actions.work)
            Column {
                AppButton(
                    entryKind(entry),
                    { onEntry(entry) },
                    focus.fillMaxWidth(),
                    enabled = entryEnabled(entry, actions) && entryState != EntryAvailability.Refused,
                    busy = entryState == EntryAvailability.Busy,
                ) { Text(entryLabel(entry, actions)) }
                entryHint(entry, actions)?.let { GroupNote(it) }
            }
        }
        if (!actions.statesAvailable && PauseEntry.SaveSlot in entries) {
            GroupNote(stringResource(R.string.pause_states_unavailable))
        }
    }
}

private fun entryKind(entry: PauseEntry): ButtonKind =
    when (entry) {
        PauseEntry.Resume -> ButtonKind.Primary
        PauseEntry.Restart, PauseEntry.Quit -> ButtonKind.Destructive
        else -> ButtonKind.Secondary
    }

private fun entryEnabled(
    entry: PauseEntry,
    actions: PauseActions,
): Boolean =
    when (entry) {
        PauseEntry.QuickSave, PauseEntry.SaveSlot, PauseEntry.LoadSlot -> actions.statesAvailable
        PauseEntry.QuickLoad -> actions.statesAvailable && actions.quick is StateListing.Present
        else -> true
    }

@Composable
private fun entryLabel(
    entry: PauseEntry,
    actions: PauseActions,
): String =
    when (entry) {
        PauseEntry.Resume -> stringResource(R.string.pause_resume)
        PauseEntry.FastForward -> fastForwardLabel(actions.fastForward)
        PauseEntry.QuickSave -> stringResource(R.string.pause_quick_save)
        PauseEntry.QuickLoad -> stringResource(R.string.pause_quick_load)
        PauseEntry.SaveSlot -> stringResource(R.string.pause_save_slot)
        PauseEntry.LoadSlot -> stringResource(R.string.pause_load_slot)
        PauseEntry.SwitchScreen -> stringResource(R.string.pause_switch_screen)
        PauseEntry.ChangeDisc -> stringResource(R.string.pause_change_disc)
        PauseEntry.Display -> stringResource(R.string.pause_display)
        PauseEntry.GameOptions -> stringResource(R.string.pause_game_options)
        PauseEntry.TouchControls -> stringResource(R.string.pause_touch_controls)
        PauseEntry.TouchProfile -> stringResource(R.string.pause_touch_profile, actions.profiles?.usedName.orEmpty())
        PauseEntry.RecalibrateTilt -> stringResource(R.string.pause_recalibrate_tilt)
        PauseEntry.Restart -> stringResource(R.string.pause_restart)
        PauseEntry.Quit -> stringResource(R.string.pause_quit)
    }

/** The explanation kept right under Quick load while it cannot be used. */
@Composable
private fun entryHint(
    entry: PauseEntry,
    actions: PauseActions,
): String? {
    if (entry != PauseEntry.QuickLoad || !actions.statesAvailable) {
        return null
    }
    if (actions.quick is StateListing.Missing) {
        return stringResource(R.string.pause_no_quick_save)
    }
    if (actions.quick is StateListing.Unreadable) {
        return stringResource(R.string.pause_quick_unreadable)
    }
    if (actions.quick is StateListing.OtherCore) {
        return stringResource(R.string.pause_quick_other_core, actions.quick.coreName)
    }
    return null
}

@Composable
private fun fastForwardLabel(fastForward: FastForward): String {
    if (fastForward.on) {
        return stringResource(R.string.pause_fast_forward_on, fastForward.speed.factor)
    }
    return stringResource(R.string.pause_fast_forward_off)
}

@Composable
private fun Grid(
    mode: SlotMode,
    slots: List<StateListing>?,
    work: PauseWork?,
    onBack: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val wide = windowColumns(STATE_SLOT_COUNT) > 1
    var perRow = SLOTS_PER_ROW
    var maxWidth = PAGE_WIDTH
    if (wide) {
        perRow = STATE_SLOT_COUNT
        maxWidth = WIDE_PAGE_WIDTH
    }
    var title = stringResource(R.string.pause_load_slot)
    if (mode == SlotMode.Save) {
        title = stringResource(R.string.pause_save_slot)
    }
    PausePage(title, onBack, maxWidth = maxWidth, contentModifier = Modifier.startFocus(slots != null)) {
        if (slots == null) {
            Text(stringResource(R.string.pause_slots_loading), Modifier.padding(8.dp))
            return@PausePage
        }
        for (row in (1..STATE_SLOT_COUNT).chunked(perRow)) {
            Row(horizontalArrangement = Arrangement.spacedBy(ENTRY_GAP), modifier = Modifier.padding(vertical = 4.dp)) {
                for (number in row) {
                    val read = slots.getOrNull(number - 1)
                    val slotState = slotAvailability(mode, number, work)
                    Slot(
                        number,
                        read,
                        actionable = mode.actionable(read) && slotState != EntryAvailability.Refused,
                        busy = slotState == EntryAvailability.Busy,
                        Modifier.weight(1f),
                    ) {
                        onPick(number)
                    }
                }
            }
        }
    }
}

@Composable
private fun Slot(
    number: Int,
    read: StateListing?,
    actionable: Boolean,
    busy: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Box(modifier) {
        OutlinedButton(
            idleOnly(busy, onClick),
            Modifier
                .fillMaxWidth()
                .height(SLOT_HEIGHT)
                .focusRing(shape)
                .busySemantics(busy),
            enabled = actionable,
            shape = shape,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.pause_slot, number))
                if (read is StateListing.Present) {
                    Picture(read.summary.png)
                    Text(formatDate(read.summary.takenAt), style = MaterialTheme.typography.bodySmall)
                } else if (read is StateListing.Unreadable) {
                    Text(stringResource(R.string.pause_slot_unreadable), style = MaterialTheme.typography.bodySmall)
                } else if (read is StateListing.OtherCore) {
                    val name = read.coreName
                    Text(stringResource(R.string.states_other_core, name), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(stringResource(R.string.pause_slot_empty), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        // In the corner: the picture and the date of a filled slot leave no room.
        if (busy) {
            BusySpinner(Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
    }
}

@Composable
private fun Picture(png: ByteArray) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, png) {
        value = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(png, 0, png.size)?.asImageBitmap() }
    }
    val decoded = bitmap
    if (decoded != null) {
        Image(decoded, contentDescription = null, modifier = Modifier.height(PICTURE_HEIGHT))
    }
}

@Composable
private fun Confirmation(
    screen: PauseScreen.Confirm,
    slots: List<StateListing>?,
    actions: PauseActions,
    onCancel: () -> Unit,
) {
    val read = slots?.getOrNull(screen.slot - 1)
    val date = if (read is StateListing.Present) formatDate(read.summary.takenAt) else ""
    if (screen.mode == SlotMode.Save) {
        var message = stringResource(R.string.pause_overwrite_message, date)
        if (read is StateListing.Unreadable) {
            message = stringResource(R.string.pause_overwrite_unreadable_message)
        }
        if (read is StateListing.OtherCore) {
            message = stringResource(R.string.pause_overwrite_other_core_message, read.coreName)
        }
        ConfirmPage(
            title = stringResource(R.string.pause_overwrite_title, screen.slot),
            message = message,
            confirm = stringResource(R.string.pause_overwrite),
            confirmKind = ButtonKind.Destructive,
            availability = slotAvailability(SlotMode.Save, screen.slot, actions.work),
            onCancel = onCancel,
            onConfirm = { actions.onSaveSlot(screen.slot) },
        )
        return
    }
    ConfirmPage(
        title = stringResource(R.string.pause_load_title, screen.slot),
        message = stringResource(R.string.pause_load_message, date),
        confirm = stringResource(R.string.pause_load),
        confirmKind = ButtonKind.Primary,
        availability = slotAvailability(SlotMode.Load, screen.slot, actions.work),
        onCancel = onCancel,
        onConfirm = { actions.onLoadSlot(screen.slot) },
    )
}

/** A question with Cancel, which has the focus, and a [confirm] button of the given kind, shown as [availability] says. */
@Composable
private fun ConfirmPage(
    title: String,
    message: String,
    confirm: String,
    confirmKind: ButtonKind,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    availability: EntryAvailability = EntryAvailability.Ready,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    PausePage(title, onCancel) {
        Text(message, Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
        Row(Modifier.fillMaxWidth().padding(top = ENTRY_GAP), horizontalArrangement = Arrangement.End) {
            AppButton(ButtonKind.Secondary, onCancel, Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
            Box(Modifier.padding(start = 12.dp)) {
                AppButton(
                    confirmKind,
                    onConfirm,
                    enabled = availability != EntryAvailability.Refused,
                    busy = availability == EntryAvailability.Busy,
                ) { Text(confirm) }
            }
        }
    }
}

@Composable
private fun DisplayScreen(
    actions: PauseActions,
    onBack: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }
    PausePage(stringResource(R.string.pause_display), onBack) {
        DisplayControls(
            actions.screen,
            actions.gameSize,
            actions.display,
            actions.hdCapable,
            actions.onDisplayChange,
            first,
        )
    }
}

internal fun formatDate(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMillis))
