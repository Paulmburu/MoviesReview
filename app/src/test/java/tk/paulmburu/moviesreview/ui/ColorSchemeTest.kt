package tk.paulmburu.moviesreview.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import tk.paulmburu.moviesreview.ui.theme.seed
import tk.paulmburu.moviesreview.ui.theme.starColor
import tk.paulmburu.moviesreview.ui.theme.tintedColorScheme

/** A poster can have any colour, so text must stay readable (WCAG AA) for every hue. */
@RunWith(RobolectricTestRunner::class)
class ColorSchemeTest {
    @Test fun textIsReadableOnEveryPosterColour() {
        for (dark in listOf(false, true)) for (hue in 0 until 360 step 5) for (strength in listOf(0f, .5f, 1f)) {
            val colors = tintedColorScheme(seed(hue.toFloat(), strength), dark)
            with(colors) {
                mapOf(
                    "onSurface" to (onSurface to surface),
                    "onSurface/container" to (onSurface to surfaceContainerHighest),
                    "onSurfaceVariant" to (onSurfaceVariant to surface),
                    "onSurfaceVariant/container" to (onSurfaceVariant to surfaceContainerHigh),
                    "primary" to (primary to surface),
                    "primary/container" to (primary to surfaceContainer),
                    "onPrimary" to (onPrimary to primary),
                    "onPrimaryContainer" to (onPrimaryContainer to primaryContainer),
                    "onSecondaryContainer" to (onSecondaryContainer to secondaryContainer),
                    "error" to (error to surface),
                    "star" to (starColor(dark) to surface),
                )
            }.forEach { (name, pair) ->
                val ratio = contrast(pair.first, pair.second)
                assertTrue("$name is $ratio at hue $hue, strength $strength, dark $dark", ratio >= 4.5f)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
        return (high + .05f) / (low + .05f)
    }
}
