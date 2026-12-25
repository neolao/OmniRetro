package dev.neolao.omniretro.home

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.CoverSearch
import dev.neolao.omniretro.cover.FetchProblem
import dev.neolao.omniretro.cover.ImageState
import dev.neolao.omniretro.cover.KeptCovers
import dev.neolao.omniretro.cover.SearchHit
import dev.neolao.omniretro.cover.SearchState
import dev.neolao.omniretro.cover.screenScraperSystemId
import dev.neolao.omniretro.cover.suggestedName
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.settings.problemText
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.BusySpinner
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.COVER_RATIO
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.MIN_TOUCH_TARGET
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import dev.neolao.omniretro.ui.focusRing
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.startFocus
import kotlinx.coroutines.launch
import java.nio.ByteBuffer

private val CARD_MIN_WIDTH = 120.dp

@StringRes
private fun searchProblemText(problem: FetchProblem): Int =
    when (problem) {
        FetchProblem.TooFast -> R.string.cover_search_too_fast
        FetchProblem.Unreachable -> R.string.cover_search_unreachable
        FetchProblem.DailyLimit, FetchProblem.Refused -> problemText(problem)
    }

/**
 * The search by name of a cover for [game] on ScreenScraper: the player edits the name, starts the search and picks one
 * of the covers found, which is kept as the game's custom cover in [covers]. Nothing is asked before the search starts;
 * leaving the screen cancels the search and drops its images.
 */
@Composable
fun CoverSearchScreen(
    game: Game,
    search: CoverSearch,
    covers: KeptCovers,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var name by remember { mutableStateOf(suggestedName(game.title)) }
    var saving by remember { mutableStateOf(false) }
    var failureText by remember { mutableStateOf<Int?>(null) }
    val state by search.state.collectAsState()
    DisposableEffect(search) { onDispose { search.close() } }

    fun start() {
        if (name.isNotBlank()) {
            failureText = null
            keyboard?.hide()
            search.search(game.system, name.trim())
        }
    }

    fun pick(bytes: ByteArray) {
        if (saving) {
            return
        }
        saving = true
        failureText = null
        scope.launch {
            failureText = keepAsCover(covers, game.key, coverJpegOf(context, bytes))
            saving = false
            if (failureText == null) {
                onBack()
            }
        }
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(stringResource(R.string.cover_search_title), onBack = onBack)
        // One scroll for all: on a phone held sideways, a fixed form would leave no room for the covers.
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CARD_MIN_WIDTH),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = FOCUS_RING_ROOM),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            wholeRow {
                Column(Modifier.readingWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.cover_search_name)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { start() }),
                    )
                    // The name is already filled in: focus on it would only open the keyboard over the covers.
                    AppButton(
                        ButtonKind.Primary,
                        onClick = ::start,
                        modifier = Modifier.startFocus(),
                        enabled = name.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.cover_search_button))
                    }
                    failureText?.let { StatusLine(StatusKind.Error, stringResource(it)) }
                }
            }
            outcomeItems(state, showConsole = screenScraperSystemId(game.system) == null, onPick = ::pick)
        }
    }
}

private fun LazyGridScope.wholeRow(content: @Composable () -> Unit) =
    item(span = {
        GridItemSpan(maxLineSpan)
    }) { content() }

private fun LazyGridScope.outcomeItems(
    state: SearchState,
    showConsole: Boolean,
    onPick: (ByteArray) -> Unit,
) {
    when (state) {
        SearchState.Idle -> Unit
        SearchState.Searching -> wholeRow { Loading(R.string.cover_search_searching) }
        SearchState.Empty -> wholeRow { StatusLine(StatusKind.Info, stringResource(R.string.cover_search_empty)) }
        is SearchState.Problem -> problemRow(state.kind)
        is SearchState.Results -> {
            wholeRow { Text(stringResource(R.string.cover_search_pick), style = MaterialTheme.typography.titleSmall) }
            state.problem?.let { problemRow(it) }
            items(state.hits) { hit -> HitCard(hit, showConsole, onPick) }
        }
    }
}

private fun LazyGridScope.problemRow(kind: FetchProblem) =
    wholeRow { StatusLine(StatusKind.Error, stringResource(searchProblemText(kind))) }

@Composable
private fun HitCard(
    hit: SearchHit,
    showConsole: Boolean,
    onPick: (ByteArray) -> Unit,
) {
    val image = hit.image
    Column(
        Modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.medium)
            .clickable(enabled = image is ImageState.Loaded) {
                if (image is ImageState.Loaded) {
                    onPick(image.bytes)
                }
            }.heightIn(min = MIN_TOUCH_TARGET),
    ) {
        CardImage(image)
        Text(
            hit.name,
            Modifier.padding(top = CARD_TEXT_GAP_DP.dp),
            maxLines = CARD_TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
        )
        if (showConsole) {
            Text(
                hit.console,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CardImage(image: ImageState) {
    val shape = MaterialTheme.shapes.medium
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(COVER_RATIO)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        when (image) {
            ImageState.Waiting -> BusySpinner()
            ImageState.Unavailable ->
                Text(
                    stringResource(R.string.cover_search_unavailable),
                    Modifier.padding(8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            is ImageState.Loaded -> LoadedImage(image.bytes)
        }
    }
}

@Composable
private fun LoadedImage(bytes: ByteArray) {
    val context = LocalContext.current
    // Bytes, never an address: the address of a media can hold the passwords.
    val request = remember(bytes) { ImageRequest.Builder(context).data(ByteBuffer.wrap(bytes)).build() }
    AsyncImage(
        model = request,
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
    )
}
