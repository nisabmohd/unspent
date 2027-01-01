package app.burrow.money.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.burrow.money.R
import app.burrow.money.ui.theme.UnspentType
import app.burrow.money.ui.theme.Shapes
import app.burrow.money.ui.theme.Space
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The share of the screen a sheet may take; the rest stays visible above it. */
private const val MAX_SHEET_FRACTION = 0.9f

/** The sheet's drag handle area (8 dp above a 4 dp handle), which sits above the content. */
private val DRAG_HANDLE = app.burrow.money.ui.theme.Size.handleArea

/**
 * Every bottom sheet in the app: opens fully, sits on the bottom edge, and leaves the top 10% of
 * the screen visible however much it holds (just the status bar while the keyboard is up). Long
 * content scrolls inside it.
 *
 * The limit is on the content, not the sheet: a height limit on the sheet itself lifts it off
 * the bottom edge. It uses the room the sheet really has, because before Android 9 the sheet's
 * window shrinks to fit above the keyboard.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnspentSheet(onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val density = LocalDensity.current
    val screen = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val navBar = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val statusBar = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    // While typing (e.g. searching icons) the keyboard takes half the screen, so the sheet may
    // grow to just under the status bar; otherwise it leaves the top 10% free.
    val topGap = if (WindowInsets.isImeVisible) statusBar + Space.small else screen * (1 - MAX_SHEET_FRACTION)
    val hold = remember { SheetHold() }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = hold.allows),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = Shapes.sheet,
        dragHandle = {
            Box(Modifier.padding(top = Space.small).size(width = app.burrow.money.ui.theme.Size.handle, height = Space.grid).clip(Shapes.pill).background(MaterialTheme.colorScheme.outline))
        },
    ) {
        BoxWithConstraints {
            val byScreen = screen - topGap - DRAG_HANDLE - navBar
            val max = if (constraints.hasBoundedHeight) minOf(byScreen, maxHeight - topGap - DRAG_HANDLE) else byScreen
            // The sheet takes focus itself, so opening one never pops up the keyboard: before
            // Android 9 the first text field in it would get focus on its own.
            // Scrolling a list back to its top stops there: it never drags or closes the sheet.
            CompositionLocalProvider(LocalSheetHold provides hold) {
                Column(Modifier.heightIn(max = max).nestedScroll(remember { ScrollStaysInside() }).keepsItsTouches().focusable(), content = content)
            }
        }
    }
}

/**
 * The sheet scroll rule (from Weft): a scroll or fling that moved the sheet's content stops when the
 * content reaches its top or end. What is left of it is used up here, so it never reaches the sheet
 * and drags or closes it. A new drag that starts with the content already at its top still moves the
 * sheet, so it can be pulled down on purpose.
 */
private class ScrollStaysInside : NestedScrollConnection {
    /** True once the current gesture (or the fling after it) has scrolled the content. */
    private var scrolledContent = false

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.y != 0f) scrolledContent = true
        return when {
            // The fling after a drag never drags the sheet, whether or not it moved the content.
            source == NestedScrollSource.SideEffect -> available
            scrolledContent -> available
            else -> Offset.Zero
        }
    }

    override suspend fun onPreFling(available: Velocity): Velocity = Velocity.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val keep = scrolledContent || consumed.y != 0f
        scrolledContent = false
        return if (keep) available else Velocity.Zero
    }
}

/**
 * Gives a touch on the sheet's content back to it when the sheet has grabbed it (from Asusual, 2026-12-25).
 * Material's sheet "settles" for 300 ms each time a scroll inside it ends, even when it doesn't move, and takes
 * any touch in that time for itself, without waiting to see where it goes. A second quick flick on a list or the
 * time wheel then dragged the sheet and closed it.
 *
 * The sheet has marked such a touch as taken before it gets here. Using up its first move ends the sheet's drag,
 * and the list under the finger picks the rest up.
 */
private fun Modifier.keepsItsTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (!down.isConsumed) return@awaitEachGesture
        do {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val moved = event.changes.any { it.positionChangedIgnoreConsumed() }
            if (moved) event.changes.forEach { it.consume() }
        } while (!moved && event.changes.any { it.pressed })
    }
}

/** Whether the sheet may close now: never during a gesture that belongs to [holdsSheet]. */
@OptIn(ExperimentalMaterial3Api::class)
private class SheetHold {
    var held = false

    /** One function for the sheet's whole life: a new one would make a new sheet state. */
    val allows: (SheetValue) -> Boolean = { it != SheetValue.Hidden || !held }
}

private val LocalSheetHold = staticCompositionLocalOf<SheetHold?> { null }

/** The sheet decides whether to close just after the finger lifts, so the hold lasts a little longer. */
private const val HOLD_AFTER_MS = 200L

/**
 * For a control that is itself dragged up and down (the time wheel): a gesture that starts on it never closes the
 * sheet around it, wherever the finger goes. Starting anywhere else still does.
 */
@Composable
fun Modifier.holdsSheet(): Modifier {
    val hold = LocalSheetHold.current ?: return this
    val scope = rememberCoroutineScope()
    DisposableEffect(hold) { onDispose { hold.held = false } }
    return pointerInput(hold) {
        var release: Job? = null
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            release?.cancel()
            hold.held = true
            try {
                do { val event = awaitPointerEvent(PointerEventPass.Final) } while (event.changes.any { it.pressed })
            } finally {
                release = scope.launch { delay(HOLD_AFTER_MS); hold.held = false }
            }
        }
    }
}

/**
 * The top of every sheet: `title` and one muted line on the left, a round close button on the right
 * (prototype: 24 dp in, 16 dp above the title).
 */
@Composable
fun SheetHeader(title: String, onClose: () -> Unit, line: String? = null) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = Space.sheet, end = Space.screen, top = Space.screen, bottom = Space.block),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(top = Space.small)) {
            Text(title, style = UnspentType.title, color = c.onSurface, modifier = Modifier.semantics { heading() })
            if (line != null) Text(line, style = UnspentType.body, color = c.onSurfaceVariant)
        }
        TonalIconButton(painterResource(R.drawable.ic_close_regular), stringResource(R.string.close), onClose)
    }
}

/**
 * Takes whatever scroll and fling a scrolling part leaves over, so none of it reaches the sheet: the
 * sheet doesn't move or close when the part runs past its top or end (time wheels, Update's notes).
 */
val KeepScrollInside: NestedScrollConnection = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/**
 * A sheet's scrolling body: 16 dp sides, takes what room is left, so the footer stays pinned. With
 * [keepScroll], scrolling back to the top stops there instead of dragging the sheet closed (long
 * text, like Update's notes); the header still drags it.
 */
@Composable
fun ColumnScope.SheetBody(keepScroll: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f, fill = false).then(if (keepScroll) Modifier.nestedScroll(KeepScrollInside) else Modifier).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen).padding(bottom = Space.small),
        verticalArrangement = Arrangement.spacedBy(Space.block),
        content = content,
    )
}

/** A sheet's pinned footer (Done, Show 14 transactions): 16 dp sides, 12 dp above and below. */
@Composable
fun SheetFooter(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.block),
        horizontalArrangement = Arrangement.spacedBy(Space.inline),
        content = content,
    )
}
