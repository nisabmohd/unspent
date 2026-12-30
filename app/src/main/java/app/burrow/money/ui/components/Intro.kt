package app.burrow.money.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.burrow.money.R
import app.burrow.money.ui.theme.Shapes
import app.burrow.money.ui.theme.Size
import app.burrow.money.ui.theme.Space
import app.burrow.money.ui.theme.UnspentType

/** Step dots (Welcome, Auto-capture intro): the current one is a 24 dp pill. */
@Composable
fun StepDots(step: Int, steps: Int, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val label = stringResource(R.string.step_of, step + 1, steps)
    Row(modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Space.small)) {
        repeat(steps) { i ->
            Box(Modifier.size(width = if (i == step) Size.dotActive else Size.dot, height = Size.dot).clip(Shapes.pill).background(if (i == step) c.primary else c.outline))
        }
    }
}

/** The rose panel that illustrates an intro step. */
@Composable
fun IntroPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(Shapes.surface).background(MaterialTheme.colorScheme.primaryContainer).padding(Space.hero),
        verticalArrangement = Arrangement.spacedBy(Space.block),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * An intro page above its buttons (Welcome 01, Auto-capture 45–47): blocks down the middle, with [gaps] above
 * each and under the last. On a shorter screen the page fits itself so the buttons never cut it: the gaps
 * close to half, then the last block goes if it is [optionalLast] (Welcome's facts), then the picture (block
 * [panel]) gets smaller. Only when that isn't enough (large text) does it scroll. Goes inside a vertical
 * scroll that fills its space: the least height is the room there is.
 */
@Composable
fun IntroPage(modifier: Modifier, gaps: List<Dp>, panel: Int, optionalLast: Boolean = false, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val all = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val room = constraints.minHeight
        val px = gaps.map { it.roundToPx() }
        val shown = if (optionalLast && all.sumOf { it.height } + px.sumOf { it / 2 } > room) all.dropLast(1) else all
        val full = px.take(shown.size) + px.last()
        val over = shown.sumOf { it.height } + full.sumOf { it / 2 } - room
        val scale = (1f - over.coerceAtLeast(0).toFloat() / shown[panel].height).takeIf { it >= INTRO_PANEL_LEAST } ?: 1f
        val heights = shown.mapIndexed { i, p -> if (i == panel) (p.height * scale).toInt() else p.height }
        // How far the gaps open between half and full, for the room left.
        val half = full.sumOf { it / 2 }
        val open = ((room - heights.sum() - half).toFloat() / (full.sum() - half).coerceAtLeast(1)).coerceIn(0f, 1f)
        val spaces = full.map { it / 2 + ((it - it / 2) * open).toInt() }
        layout(constraints.maxWidth, maxOf(room, heights.sum() + spaces.sum())) {
            var y = 0
            shown.forEachIndexed { i, p ->
                y += spaces[i]
                val x = (constraints.maxWidth - p.width) / 2
                if (i == panel && scale < 1f) p.placeRelativeWithLayer(x, y) {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                } else p.placeRelative(x, y)
                y += heights[i]
            }
        }
    }
}

/** An intro's picture gets no smaller than this; past it the page scrolls. */
private const val INTRO_PANEL_LEAST = 0.65f

/** A white card inside the panel, slightly tilted like the design. */
@Composable
fun IntroCard(modifier: Modifier = Modifier, tilt: Float = 0f, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.rotate(tilt).clip(Shapes.surface).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(horizontal = Space.card, vertical = Space.block),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.block),
        content = content,
    )
}

/** A small tilted card with content stacked (Welcome's budget and bill, the intro's two promises). */
@Composable
fun IntroTile(modifier: Modifier = Modifier, tilt: Float = 0f, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.rotate(tilt).clip(Shapes.surface).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(Space.card),
        verticalArrangement = Arrangement.spacedBy(Space.small),
        content = content,
    )
}

/** What the app covers, under Welcome's line (01): outlined pills, nothing to tap. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun IntroFacts(facts: List<Pair<Int, Int>>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.small, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(Space.small)) {
        facts.forEach { (icon, label) ->
            Row(
                Modifier.heightIn(min = Size.chip).border(Size.outline, c.outline, Shapes.pill).padding(horizontal = Space.block),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.small),
            ) {
                Icon(painterResource(icon), null, tint = c.onSurfaceVariant, modifier = Modifier.size(Size.iconSmall))
                Text(stringResource(label), style = UnspentType.button, color = c.onSurfaceVariant)
            }
        }
    }
}

/**
 * The Unspent mark on a rounded square of the chosen colour (Welcome, About): white and rose notes, as on the
 * launcher. In dark the tile is pale, so the notes are drawn in one dark colour.
 */
@Composable
fun UnspentLogo(size: Dp, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Box(modifier.size(size).clip(Shapes.logo(size)).background(c.primary), contentAlignment = Alignment.Center) {
        // The launcher's own drawing: 72 of its 108 dp canvas show (tools/unspent_mark.py).
        if (c.primary.luminance() < c.onPrimary.luminance()) Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(size * 1.5f))
        // The mark takes the launcher icon's share of the tile (299 of 512 wide): 299/452.
        else Icon(painterResource(R.drawable.ic_notification), null, tint = c.onPrimary, modifier = Modifier.size(size * 0.661f))
    }
}
