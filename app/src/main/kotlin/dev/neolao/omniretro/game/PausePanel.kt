package dev.neolao.omniretro.game

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.DisplaySettings
import dev.neolao.omniretro.rom.GameSize
import dev.neolao.omniretro.rom.ScreenKind
import dev.neolao.omniretro.settings.DisplayControls
import dev.neolao.omniretro.state.STATE_SLOT_COUNT
import dev.neolao.omniretro.state.StateRead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private val SCRIM = Color(0xE6101223)

// Lighter than the menu scrim: the picture shows through so a filter can be judged.
private val DISPLAY_SCRIM = Color(0x66101223)
internal val DISPLAY_CARD = Color(0xE6101223)
private const val SLOTS_PER_ROW = 2
internal val ENTRY_WIDTH = 280.dp
private val PICTURE_HEIGHT = 80.dp
private val SLOT_HEIGHT = 150.dp
internal val SLOT_SHAPE = RoundedCornerShape(12.dp)

/**
 * What the pause panel shows and does. [quick] is the quick save as stored, null while it is being read;
 * [statesAvailable] is false without a save folder; [error] is what the last action did wrong;
 * [display] is the picture setting of the game's system, drawn for its [screen] and [gameSize].
 */
class PauseActions(
    val quick: StateRead?,
    val statesAvailable: Boolean,
    val error: String?,
    val loadSlots: suspend () -> List<StateRead>?,
    val onResume: () -> Unit,
    val fastForward: FastForward,
    val onFastForward: () -> Unit,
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
    val onRestart: () -> Unit,
    val onQuit: () -> Unit,
)

@Composable
fun PausePanel(actions: PauseActions) {
    var screen by remember { mutableStateOf<PauseScreen>(PauseScreen.Menu) }
    var slots by remember { mutableStateOf<List<StateRead>?>(null) }
    var editor by remember { mutableStateOf(actions.touchEdit.newEditor()) }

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
    val scrim = if (screen == PauseScreen.Display || screen == PauseScreen.GameOptions) DISPLAY_SCRIM else SCRIM
    Column(
        Modifier
            .fillMaxSize()
            .background(scrim)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        actions.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp)) }
        val current = screen
        when (current) {
            PauseScreen.Menu ->
                Menu(
                    actions,
                    onGrid = { mode -> screen = PauseScreen.Grid(mode) },
                    onDisplay = { screen = PauseScreen.Display },
                    onGameOptions = { screen = PauseScreen.GameOptions },
                    onProfiles = { screen = PauseScreen.Profiles },
                    onTouchControls = {
                        editor = actions.touchEdit.newEditor()
                        screen = PauseScreen.TouchEdit
                    },
                    onRestart = { screen = PauseScreen.ConfirmRestart },
                )
            PauseScreen.Display -> DisplayScreen(actions)
            PauseScreen.GameOptions ->
                GameOptionsScreen(
                    actions.gameOptions,
                    onReset = { screen = PauseScreen.ConfirmResetOptions },
                )
            PauseScreen.ConfirmResetOptions ->
                ResetOptionsConfirmation(
                    onCancel = { screen = PauseScreen.GameOptions },
                    onReset = {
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
            PauseScreen.ConfirmRestart -> RestartConfirmation(actions) { screen = PauseScreen.Menu }
            is PauseScreen.Grid -> {
                LaunchedEffect(Unit) { slots = actions.loadSlots().orEmpty() }
                Grid(current.mode, slots) { number -> pick(current.mode, number, slots, actions) { screen = it } }
            }
            is PauseScreen.Confirm -> Confirmation(current, slots, actions) { screen = PauseScreen.Grid(current.mode) }
            PauseScreen.TouchEdit, PauseScreen.ConfirmDiscard -> Unit
        }
    }
}

private fun pick(
    mode: SlotMode,
    number: Int,
    slots: List<StateRead>?,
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

@Composable
private fun Menu(
    actions: PauseActions,
    onGrid: (SlotMode) -> Unit,
    onDisplay: () -> Unit,
    onGameOptions: () -> Unit,
    onProfiles: () -> Unit,
    onTouchControls: () -> Unit,
    onRestart: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }
    val states = actions.statesAvailable
    val quickLoadable = actions.quick is StateRead.Loaded
    Entry(stringResource(R.string.pause_resume), actions.onResume, Modifier.focusRequester(first))
    Entry(fastForwardLabel(actions.fastForward), actions.onFastForward)
    Entry(stringResource(R.string.pause_quick_save), actions.onQuickSave, enabled = states)
    Entry(stringResource(R.string.pause_quick_load), actions.onQuickLoad, enabled = states && quickLoadable)
    if (states && actions.quick is StateRead.Missing) {
        Text(stringResource(R.string.pause_no_quick_save), style = MaterialTheme.typography.bodySmall)
    }
    if (states && actions.quick is StateRead.Unreadable) {
        Text(stringResource(R.string.pause_quick_unreadable), style = MaterialTheme.typography.bodySmall)
    }
    Entry(stringResource(R.string.pause_save_slot), { onGrid(SlotMode.Save) }, enabled = states)
    Entry(stringResource(R.string.pause_load_slot), { onGrid(SlotMode.Load) }, enabled = states)
    if (!states) {
        Text(stringResource(R.string.pause_states_unavailable), style = MaterialTheme.typography.bodySmall)
    }
    Entry(stringResource(R.string.pause_display), onDisplay)
    Entry(stringResource(R.string.pause_game_options), onGameOptions)
    Entry(stringResource(R.string.pause_touch_controls), onTouchControls)
    val profiles = actions.profiles
    if (profiles != null) {
        Entry(stringResource(R.string.pause_touch_profile, profiles.usedName), onProfiles)
    }
    Entry(stringResource(R.string.pause_restart), onRestart)
    Entry(stringResource(R.string.pause_quit), actions.onQuit)
}

@Composable
private fun fastForwardLabel(fastForward: FastForward): String {
    if (fastForward.on) {
        return stringResource(R.string.pause_fast_forward_on, fastForward.speed.factor)
    }
    return stringResource(R.string.pause_fast_forward_off)
}

@Composable
private fun Entry(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(onClick, modifier.width(ENTRY_WIDTH).padding(vertical = 2.dp), enabled = enabled) { Text(label) }
}

@Composable
private fun Grid(
    mode: SlotMode,
    slots: List<StateRead>?,
    onPick: (Int) -> Unit,
) {
    if (slots == null) {
        Text(stringResource(R.string.pause_slots_loading))
        return
    }
    for (row in (1..STATE_SLOT_COUNT).chunked(SLOTS_PER_ROW)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            for (number in row) {
                Slot(number, slots.getOrNull(number - 1), actionable = mode.actionable(slots.getOrNull(number - 1))) {
                    onPick(number)
                }
            }
        }
    }
}

@Composable
private fun Slot(
    number: Int,
    read: StateRead?,
    actionable: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick,
        Modifier.width(ENTRY_WIDTH / 2 + 40.dp).height(SLOT_HEIGHT),
        enabled = actionable,
        shape = SLOT_SHAPE,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.pause_slot, number))
            if (read is StateRead.Loaded) {
                Picture(read.file.png)
                Text(formatDate(read.file.takenAt), style = MaterialTheme.typography.bodySmall)
            } else if (read is StateRead.Unreadable) {
                Text(stringResource(R.string.pause_slot_unreadable), style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.pause_slot_empty), style = MaterialTheme.typography.bodySmall)
            }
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
    slots: List<StateRead>?,
    actions: PauseActions,
    onCancel: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    val read = slots?.getOrNull(screen.slot - 1)
    val date = if (read is StateRead.Loaded) formatDate(read.file.takenAt) else ""
    if (screen.mode == SlotMode.Save) {
        Text(stringResource(R.string.pause_overwrite_title, screen.slot), style = MaterialTheme.typography.titleMedium)
        val message =
            if (read is StateRead.Unreadable) {
                stringResource(R.string.pause_overwrite_unreadable_message)
            } else {
                stringResource(R.string.pause_overwrite_message, date)
            }
        Text(message, Modifier.padding(bottom = 8.dp))
    } else {
        Text(stringResource(R.string.pause_load_title, screen.slot), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.pause_load_message, date), Modifier.padding(bottom = 8.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        OutlinedButton(
            onCancel,
            Modifier.focusRequester(cancelFocus),
        ) { Text(stringResource(R.string.settings_cancel)) }
        val confirm = {
            if (screen.mode == SlotMode.Save) {
                actions.onSaveSlot(
                    screen.slot,
                )
            } else {
                actions.onLoadSlot(screen.slot)
            }
        }
        val label = if (screen.mode == SlotMode.Save) R.string.pause_overwrite else R.string.pause_load
        Button(confirm, Modifier.padding(start = 8.dp)) { Text(stringResource(label)) }
    }
}

@Composable
private fun DisplayScreen(actions: PauseActions) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }
    Column(
        Modifier.width(ENTRY_WIDTH).background(DISPLAY_CARD, SLOT_SHAPE).padding(12.dp),
    ) {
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

@Composable
private fun ResetOptionsConfirmation(
    onCancel: () -> Unit,
    onReset: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    Text(stringResource(R.string.game_options_reset_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.game_options_reset_message), Modifier.padding(bottom = 8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        OutlinedButton(
            onCancel,
            Modifier.focusRequester(cancelFocus),
        ) { Text(stringResource(R.string.settings_cancel)) }
        Button(onReset, Modifier.padding(start = 8.dp)) { Text(stringResource(R.string.game_options_reset_confirm)) }
    }
}

@Composable
private fun RestartConfirmation(
    actions: PauseActions,
    onCancel: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    Text(stringResource(R.string.pause_restart_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.pause_restart_message), Modifier.padding(bottom = 8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        OutlinedButton(
            onCancel,
            Modifier.focusRequester(cancelFocus),
        ) { Text(stringResource(R.string.settings_cancel)) }
        Button(actions.onRestart, Modifier.padding(start = 8.dp)) { Text(stringResource(R.string.pause_restart)) }
    }
}

internal fun formatDate(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMillis))
