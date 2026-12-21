package app.burrow.money.ui.theme

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Text stays readable on every container with the phone's wallpaper colours, whatever roles the system gives. */
class WallpaperColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun textIsReadableOnContainers() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (dark in listOf(false, true)) {
            val c = wallpaperColorScheme(context, dark)
            val pairs = mapOf(
                "tile title" to (c.onSurface to c.secondaryContainer), "tile line" to (c.onSurfaceVariant to c.secondaryContainer),
                "note, selected tab" to (c.onSecondaryContainer to c.secondaryContainer), "hero" to (c.onPrimaryContainer to c.primaryContainer),
                "tertiary" to (c.onTertiaryContainer to c.tertiaryContainer), "error" to (c.onErrorContainer to c.errorContainer),
                "button" to (c.onPrimary to c.primary), "card" to (c.onSurfaceVariant to c.surfaceContainerLow),
            )
            for ((name, p) in pairs) contrast(p.first, p.second).let { assertTrue("$name, dark=$dark: $it", it >= 4.5f) }
        }
    }
}
