package app.burrow.money.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext

private val LocalDarkTheme = staticCompositionLocalOf { false }

/** The phone's contrast is set to high (Android 14+): darker words and an outline on every container (314, 315). */
val LocalHighContrast = staticCompositionLocalOf { false }

/** A card, row, tile or note: [shape] filled with [color], outlined when the phone asks for high contrast. */
@Composable
fun Modifier.container(shape: androidx.compose.ui.graphics.Shape, color: androidx.compose.ui.graphics.Color): Modifier = clip(shape).background(color)
    .then(if (LocalHighContrast.current) Modifier.border(Size.outline, MaterialTheme.colorScheme.outline, shape) else Modifier)

/** Android's own scale: 0 standard, 0.5 medium, 1 high. */
private const val HIGH_CONTRAST = 0.75f

@Composable
private fun rememberHighContrast(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
    val context = LocalContext.current
    val ui = remember(context) { context.getSystemService(android.app.UiModeManager::class.java) } ?: return false
    var contrast by remember { mutableFloatStateOf(ui.contrast) }
    DisposableEffect(ui) {
        val listener = android.app.UiModeManager.ContrastChangeListener { contrast = it }
        ui.addContrastChangeListener(context.mainExecutor, listener)
        onDispose { ui.removeContrastChangeListener(listener) }
    }
    return contrast >= HIGH_CONTRAST
}

@Composable
fun ThemeSettings.isDark(): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun UnspentTheme(settings: ThemeSettings = ThemeSettings(), content: @Composable () -> Unit) {
    val dark = settings.isDark()
    val context = LocalContext.current
    val dynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val high = rememberHighContrast()
    val base = when {
        dynamic -> wallpaperColorScheme(context, dark)
        else -> remember(settings.accentHue, dark) { seedColorScheme(settings.accentHue, dark) }
    }
    val colors = remember(base, high, dark) { if (high) highContrast(base, dark) else base }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val type = remember(settings.font, settings.textSize, rtl) { unspentTypography(settings.font, settings.textSize.scale, rtl) }
    CompositionLocalProvider(LocalDarkTheme provides dark, LocalHighContrast provides high) {
        MaterialTheme(colorScheme = colors, typography = type, content = content)
    }
}

/**
 * The phone's wallpaper colours. From Android 14 the system's own container roles can be mid-dark with white text
 * (a contrast setting, some phones), while tiles, the hero, notes and the selected tab are designed as pale
 * containers with dark text, as in [seedColorScheme]. So containers come from the wallpaper's palette at fixed
 * tones, and red stays the app's red (user, 2026-12-25: dark text on a dark tile in More).
 */
@androidx.annotation.RequiresApi(Build.VERSION_CODES.S)
internal fun wallpaperColorScheme(context: android.content.Context, dark: Boolean): androidx.compose.material3.ColorScheme {
    fun c(id: Int) = androidx.compose.ui.graphics.Color(context.getColor(id))
    val own = seedColorScheme(AccentSeeds.first().first, dark)
    return if (dark) dynamicDarkColorScheme(context).copy(
        primaryContainer = c(android.R.color.system_accent1_700), onPrimaryContainer = c(android.R.color.system_accent1_100),
        secondaryContainer = c(android.R.color.system_accent2_700), onSecondaryContainer = c(android.R.color.system_accent2_100),
        tertiaryContainer = c(android.R.color.system_accent3_700), onTertiaryContainer = c(android.R.color.system_accent3_100),
        error = own.error, onError = own.onError, errorContainer = own.errorContainer, onErrorContainer = own.onErrorContainer,
    ) else dynamicLightColorScheme(context).copy(
        primaryContainer = c(android.R.color.system_accent1_100), onPrimaryContainer = c(android.R.color.system_accent1_900),
        secondaryContainer = c(android.R.color.system_accent2_100), onSecondaryContainer = c(android.R.color.system_accent2_900),
        tertiaryContainer = c(android.R.color.system_accent3_100), onTertiaryContainer = c(android.R.color.system_accent3_900),
        error = own.error, onError = own.onError, errorContainer = own.errorContainer, onErrorContainer = own.onErrorContainer,
    )
}

/** Category colours follow light/dark only. */
@Composable @ReadOnlyComposable
fun categoryColors(hue: Float): CategoryColors = categoryColors(hue, LocalDarkTheme.current)

/** [successSwipeColors] for the current light/dark. */
@Composable
fun successSwipeColors(): SwipeColors = successSwipeColors(LocalDarkTheme.current)

/** [ghostColors] for the current light/dark. */
@Composable @ReadOnlyComposable
fun ghostColors(): GhostColors = ghostColors(MaterialTheme.colorScheme, LocalDarkTheme.current)
