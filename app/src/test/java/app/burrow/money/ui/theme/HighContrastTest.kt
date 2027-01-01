package app.burrow.money.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** A phone set to high contrast (314, 315): every accent, light and dark, reads at 7:1 on its containers. */
class HighContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun wordsReadAtSevenToOne() {
        for ((hue, _) in AccentSeeds) for (dark in listOf(false, true)) {
            val c = highContrast(seedColorScheme(hue, dark), dark)
            val pairs = mapOf(
                "note" to (c.onPrimaryContainer to c.primaryContainer), "tile line" to (c.onSurfaceVariant to c.secondaryContainer),
                "over budget" to (c.onErrorContainer to c.errorContainer), "row line" to (c.onSurfaceVariant to c.surfaceContainerLow),
            )
            for ((name, p) in pairs) contrast(p.first, p.second).let { assertTrue("$name, hue=$hue, dark=$dark: $it", it >= 7f) }
        }
    }
}
