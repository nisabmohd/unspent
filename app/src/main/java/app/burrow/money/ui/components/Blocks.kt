package app.burrow.money.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Path
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.burrow.money.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import app.burrow.money.ui.theme.WidgetValueMinSize
import androidx.compose.ui.unit.dp
import app.burrow.money.ui.theme.UnspentType
import app.burrow.money.ui.theme.Shapes
import app.burrow.money.ui.theme.Size
import app.burrow.money.ui.theme.Space
import app.burrow.money.ui.theme.container
import app.burrow.money.ui.theme.categoryColors

/*
 * Page-level building blocks (docs/COMPONENTS.md). The "Lite" rules:
 * - ONE hero in the app (Today's budget). Every other screen starts with [CenterHeader].
 * - Notes always sit at the top of a page, before any card ([Note]).
 * - No buttons inside cards; one main action per screen.
 */

/**
 * The centred header used by every non-tab screen and list summary: 64 dp icon circle, title,
 * big plain amount, one line, optional thin progress bar. Over budget: amount and line in error.
 */
@Composable
fun CenterHeader(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    progress: Float? = null,
    bad: Boolean = false,
) {
    val c = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(vertical = Space.small), horizontalAlignment = Alignment.CenterHorizontally) {
        icon()
        Spacer(Modifier.height(Space.block))
        Text(title, style = UnspentType.titleSmall, color = c.onSurface)
        Text(value, style = UnspentType.display, color = if (bad) c.error else c.onSurface)
        if (line != null) Text(line, style = UnspentType.body, color = if (bad) c.error else c.onSurfaceVariant, textAlign = TextAlign.Center)
        if (progress != null) {
            Spacer(Modifier.height(Space.block))
            ThinBar(progress, if (bad) c.error else c.primary, Modifier.padding(horizontal = Space.grid))
        }
    }
}

/** 8 dp rounded progress bar. */
@Composable
fun ThinBar(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(Size.thinBar).clip(Shapes.pill).background(MaterialTheme.colorScheme.secondaryContainer)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(Size.thinBar).clip(Shapes.pill).background(color))
    }
}

/**
 * The one notice in the app (kit 25 Dec part 2, 280–294): a list row on the pink primary container. A 40 dp circle, the
 * title and one line; a chevron when the whole note opens something ([onClick]); otherwise its answers under the words
 * on the right, a quiet Not now ([onDismiss]) and one pill ([action]). [icons]: one, or up to four as a 2 × 2 cluster
 * when the note covers several things (the optional extras). [bad]: over budget, the only red one. It is always first on
 * its page. With CheckCard it is the one card allowed to hold buttons (DESIGN rule 4's exceptions).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Note(
    icons: List<Painter>,
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    bad: Boolean = false,
) {
    val c = MaterialTheme.colorScheme
    val fg = if (bad) c.onErrorContainer else c.onPrimaryContainer
    // Large text: no icon, the words take the whole width.
    val large = isLargeText()
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides fg) {
        Column(
            modifier.fillMaxWidth().heightIn(min = Size.note).container(Shapes.surface, if (bad) c.errorContainer else c.primaryContainer)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = Space.card, vertical = Space.block),
            verticalArrangement = Arrangement.spacedBy(Space.small, Alignment.CenterVertically),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.card)) {
                if (!large) NoteIcon(icons, fg)
                Column(Modifier.weight(1f)) {
                    Text(title, style = UnspentType.titleSmall, color = fg)
                    if (line != null) Text(line, style = UnspentType.body, color = fg.copy(alpha = app.burrow.money.ui.theme.Alpha.onTintLine))
                }
                if (onClick != null) Icon(painterResource(R.drawable.ic_chevron_right_regular), null, tint = fg, modifier = Modifier.size(Size.icon))
            }
            if (action != null && onAction != null) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.small, Alignment.End), itemVerticalAlignment = Alignment.CenterVertically) {
                    if (onDismiss != null) TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now), style = UnspentType.button, color = fg) }
                    UnspentButton(action, onAction, kind = ButtonKind.SURFACE, height = Size.buttonSmall)
                }
            }
        }
    }
}

@Composable
fun Note(
    icon: Painter,
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    bad: Boolean = false,
) = Note(listOf(icon), title, modifier, line, action, onAction, onDismiss, onClick, bad)

/** The note's circle: one icon, or two to four small ones in rows of two. */
@Composable
private fun NoteIcon(icons: List<Painter>, tint: Color) {
    Box(Modifier.size(Size.iconCircle).clip(Shapes.pill).background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        if (icons.size == 1) Icon(icons.first(), null, tint = tint, modifier = Modifier.size(Size.iconInCircle))
        else Column(verticalArrangement = Arrangement.spacedBy(Space.row)) {
            icons.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.row)) { pair.forEach { Icon(it, null, tint = tint, modifier = Modifier.size(Size.iconCluster)) } }
            }
        }
    }
}

/**
 * Something to know, with nothing to tap: a circle icon, a title and a line, no row behind it (lists hold only rows
 * you can tap). [done] adds a ✓.
 */
@Composable
fun FactLine(icon: Painter, title: String, line: String, modifier: Modifier = Modifier, done: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().padding(horizontal = Space.small, vertical = Space.grid), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.card)) {
        IconCircle(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = UnspentType.bodyLarge, color = c.onSurface)
            Text(line, style = UnspentType.body, color = c.onSurfaceVariant)
        }
        if (done) Icon(painterResource(R.drawable.ic_check_regular), null, tint = c.primary, modifier = Modifier.size(Size.iconButton20))
    }
}

/** One fact of a [FactGrid]: a small icon and label, the value, a quiet line. */
@androidx.compose.runtime.Immutable
data class Fact(@androidx.annotation.DrawableRes val icon: Int, val label: String, val value: String, val line: String)

/** A few facts on one card, two to a row (one at large text): a goal saved in full (292). Nothing in it is tapped. */
@Composable
fun FactGrid(facts: List<Fact>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().container(Shapes.surface, c.surfaceContainerLow).padding(Space.card), verticalArrangement = Arrangement.spacedBy(Space.block)) {
        facts.chunked(if (halvesPairUp()) 2 else 1).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.block)) {
                row.forEach { f ->
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                            Icon(painterResource(f.icon), null, tint = c.onSurfaceVariant, modifier = Modifier.size(Size.iconSmall))
                            Text(f.label, style = UnspentType.label, color = c.onSurfaceVariant)
                        }
                        Text(f.value, style = UnspentType.titleSmall, color = c.onSurface, modifier = Modifier.padding(top = Space.grid))
                        Text(f.line, style = UnspentType.body, color = c.onSurfaceVariant)
                    }
                }
                if (row.size == 1 && facts.size > 1 && halvesPairUp()) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Home / Insights widget. Half width = fixed 184 dp so a row is always even. A widget alone on a
 * row becomes [wide]: text left, visual right (104 dp ring), height wraps content.
 */
@Composable
fun Widget(
    label: String,
    icon: Painter,
    value: String,
    line: String,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    onClick: (() -> Unit)? = null,
    visual: (@Composable () -> Unit)? = null,
    /** Extra content under the text (Money in and out's figures), wide widgets only. */
    body: (@Composable ColumnScope.() -> Unit)? = null,
    /** Half widgets are 184 dp; Plan's two small ones size to their content (22). */
    fixedHeight: Boolean = true,
) {
    val c = MaterialTheme.colorScheme
    // Large text puts a wide widget's visual under the words so neither is squeezed.
    val large = isLargeText()
    // Size first, then shape and padding, so a half widget is 184 dp tall in total. It grows past
    // that when bigger text needs room, instead of squashing its ring or chart ([PairRow] evens a pair).
    val base = modifier.then(if (wide) Modifier.fillMaxWidth() else if (fixedHeight) Modifier.heightIn(min = Size.widgetHalf) else Modifier)
        .container(Shapes.surface, c.surfaceContainerLow)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(Space.card)
    if (wide && !large) {
        Column(base) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { WidgetText(label, icon, value, line) }
                visual?.invoke()
            }
            body?.invoke(this)
        }
    } else {
        Column(base) {
            WidgetText(label, icon, value, line)
            if (visual != null) {
                if (fixedHeight && !wide) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(Space.block))
                visual()
            }
            body?.invoke(this)
        }
    }
}

@Composable
private fun ColumnScope.WidgetText(label: String, icon: Painter, value: String, line: String) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.small)) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(Size.iconSmall))
        Text(label, style = UnspentType.label, color = c.onSurfaceVariant)
    }
    if (value.isNotEmpty()) {
        Spacer(Modifier.height(Space.block))
        // One line always: a long name ("Food & drinks" at large text) shrinks to fit, then ends in "…".
        BasicText(
            value, style = UnspentType.title.copy(color = c.onSurface), maxLines = 1, overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = WidgetValueMinSize, maxFontSize = UnspentType.title.fontSize),
        )
    }
    if (line.isNotEmpty()) Text(line, style = UnspentType.body, color = c.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
}

/**
 * Empty state: the picture ([Ghost] for an empty list or no results, [Cookie] for a status such as
 * done or deleted), title, one line, one tonal button. [top] is 32 dp under the illustrated one.
 */
@Composable
fun EmptyState(shape: (@Composable () -> Unit)?, title: String, line: String, button: (@Composable () -> Unit)? = null, top: androidx.compose.ui.unit.Dp = Space.emptyTop) {
    Column(Modifier.fillMaxWidth().padding(top = top, bottom = Space.empty, start = Space.sheet, end = Space.sheet), horizontalAlignment = Alignment.CenterHorizontally) {
        // No picture under a card that already has some (Today's setup card).
        if (shape != null) { shape(); Spacer(Modifier.height(Space.screen)) }
        Text(title, style = UnspentType.title, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Space.small))
        Text(line, style = UnspentType.body, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = Size.emptyLine))
        if (button != null) { Spacer(Modifier.height(Space.sheet)); button() }
    }
}

/**
 * The wavy "cookie" behind an empty state's icon (prototype `cookie()`): 9 soft bumps,
 * primaryContainer, the icon centred at 42% in onPrimaryContainer.
 */
@Composable
fun Cookie(icon: Painter, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Box(modifier.size(Size.emptyShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r0 = size.minDimension / 2
            val path = Path()
            for (i in 0..180) {
                val t = 2 * Math.PI * i / 180
                val r = r0 * (1 - COOKIE_AMP + COOKIE_AMP * cos(COOKIE_BUMPS * t))
                val x = (center.x + r * cos(t)).toFloat()
                val y = (center.y + r * sin(t)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, c.primaryContainer)
        }
        Icon(icon, null, tint = c.onPrimaryContainer, modifier = Modifier.fillMaxSize(0.42f))
    }
}

private const val COOKIE_BUMPS = 9
private const val COOKIE_AMP = 0.075

/**
 * The illustrated empty state's picture (COMPONENTS § Empty state): two ghost rows tilted like loose
 * cards. The front one holds a small circle with the subject's icon ([hue] = the account's own colour,
 * otherwise neutral) and pill bars. Used for every "empty / no results" state; status screens (done,
 * deleted) keep the [Cookie].
 */
@Composable
fun Ghost(icon: Painter, hue: Float? = null) {
    val c = MaterialTheme.colorScheme
    val g = app.burrow.money.ui.theme.ghostColors()
    val card: (Color) -> Modifier = { fill ->
        val tint = g.shadowTint ?: c.scrim
        Modifier
            .shadow(Size.ghostShadow, Shapes.ghost, ambientColor = tint.copy(alpha = g.shadowAlpha), spotColor = tint.copy(alpha = g.shadowAlpha))
            .then(
                if (g.nearShadowAlpha > 0f) Modifier.shadow(Size.ghostShadowNear, Shapes.ghost, ambientColor = tint.copy(alpha = g.nearShadowAlpha), spotColor = tint.copy(alpha = g.nearShadowAlpha))
                else Modifier,
            )
            .background(fill, Shapes.ghost)
            .then(g.line?.let { Modifier.border(Size.ghostHairline, it, Shapes.ghost) } ?: Modifier)
            .padding(horizontal = Space.card, vertical = Size.ghostPadV)
    }
    val bar: @Composable (Float, Color) -> Unit = { w, col -> Box(Modifier.fillMaxWidth(w).height(Size.ghostLine).background(col, Shapes.pill)) }
    Box(Modifier.size(Size.ghostWidth, Size.ghostHeight).clearAndSetSemantics { }) {
        Column(
            Modifier.padding(top = Size.ghostBackTop).rotate(GHOST_BACK_TILT)
                // See-through without an offscreen layer: .alpha() clipped the card's shadow and tilted corners to its box.
                .graphicsLayer { alpha = g.backAlpha; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }
                .size(Size.ghostBackWidth, Size.ghostBackHeight).then(card(g.back)),
            verticalArrangement = Arrangement.spacedBy(Size.ghostLine, Alignment.CenterVertically),
        ) { bar(0.6f, g.barBack); bar(0.8f, g.barBack) }
        Column(
            Modifier.padding(start = Size.ghostFrontStart, top = Size.ghostFrontTop).rotate(GHOST_FRONT_TILT).size(Size.ghostFrontWidth, Size.ghostFrontHeight).then(card(g.front)),
            verticalArrangement = Arrangement.spacedBy(Size.ghostLine),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.inline + Space.row)) {
                val colors = hue?.let { categoryColors(it) }
                Box(Modifier.size(Size.ghostCircle).background(colors?.container ?: g.circle, Shapes.pill), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = colors?.onContainer ?: c.onSurfaceVariant, modifier = Modifier.size(Size.ghostIcon))
                }
                bar(0.52f, g.barFront)
            }
            bar(0.86f, g.barFront); bar(0.58f, g.barFront)
        }
    }
}

private const val GHOST_BACK_TILT = -7f
private const val GHOST_FRONT_TILT = 4f

/** The 64 dp icon circle that opens a centred header (primaryContainer). */
@Composable
fun HeaderIcon(icon: Painter, neutral: Boolean = false) {
    val c = MaterialTheme.colorScheme
    // Neutral for something that isn't yours (a built-in pack, 118); primaryContainer otherwise.
    if (neutral) IconCircle(icon, size = Size.iconCircleBig)
    else IconCircle(icon, size = Size.iconCircleBig, container = c.primaryContainer, content = c.onPrimaryContainer)
}

/**
 * The centred header when the big line is words, not an amount (Auto-capture: "142 payments
 * recorded"): 64 dp icon circle, `title`, one muted line.
 */
@Composable
fun CenterTitleHeader(icon: Painter, title: String, modifier: Modifier = Modifier, line: String? = null) {
    val c = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(vertical = Space.small), horizontalAlignment = Alignment.CenterHorizontally) {
        HeaderIcon(icon)
        Spacer(Modifier.height(Space.block))
        Text(title, style = UnspentType.title, color = c.onSurface, textAlign = TextAlign.Center)
        if (line != null) Text(line, style = UnspentType.body, color = c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = Size.headerLine))
    }
}

/**
 * A More status tile (53): two to a row, 24 dp, a coloured circle top-left, the status top-right
 * ("On", "2:10 PM"), a title and one line. Tinted while the thing is on.
 */
@Composable
fun StatusTile(icon: Painter, hue: Float, status: String?, title: String, line: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier.container(Shapes.surface, if (on) c.secondaryContainer else c.surfaceContainerLow).clickable(onClick = onClick).padding(Space.card),
        verticalArrangement = Arrangement.spacedBy(Space.group),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            IconCircle(icon, hue = hue)
            Spacer(Modifier.weight(1f))
            if (status != null) Text(status, style = UnspentType.label, color = c.onSurfaceVariant)
        }
        // The words sit at the bottom, so a pair lines up when one title takes two lines (337).
        Spacer(Modifier.heightIn(min = Space.small).weight(1f))
        // Two lines for a long name ("Automatisch erfassen"); a single word too wide for half a 320 dp screen shrinks.
        androidx.compose.foundation.text.BasicText(
            title, style = UnspentType.titleSmall.copy(color = c.onSurface), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = UnspentType.button.fontSize, maxFontSize = UnspentType.titleSmall.fontSize),
        )
        Text(line, style = UnspentType.body, color = c.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/**
 * Half widgets and tiles pair up two to a row — except at large text (153–157), where each takes
 * its own row so nothing is squeezed.
 */
@Composable
fun halvesPairUp(): Boolean = !isLargeText()

/** Two halves (Insights' A day + Biggest, More's tiles): side by side, or stacked at large text. */
@Composable
fun PairRow(modifier: Modifier = Modifier, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (halvesPairUp()) {
        // As tall as the taller half, so a pair stays even when one grows.
        Row(modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.block)) {
            first(Modifier.weight(1f).fillMaxHeight()); second(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.block)) { first(Modifier.fillMaxWidth()); second(Modifier.fillMaxWidth()) }
    }
}
