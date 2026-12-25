package tk.paulmburu.moviesreview.ui.theme

import android.graphics.Bitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * The tint a colour scheme is built from: a point on Oklab's a/b plane. Its angle is the hue and its
 * distance from the centre (0..1) the strength, so animating between two seeds never cycles through
 * unrelated hues.
 */
typealias Seed = Offset

fun seed(hueDegrees: Float, strength: Float = 1f): Seed {
    val angle = hueDegrees * PI.toFloat() / 180f
    return Offset(cos(angle) * strength, sin(angle) * strength)
}

val CrimsonSeed = seed(12f)

/** The amber of rating stars, which stays the same under every tint. */
val LocalStarColor = staticCompositionLocalOf { Color.Unspecified }

fun starColor(dark: Boolean) = if (dark) oklch(.84f, .12f, 80f) else oklch(.52f, .12f, 65f)

fun oklch(lightness: Float, chroma: Float, hueDegrees: Float): Color {
    val angle = hueDegrees * PI.toFloat() / 180f
    return Color(lightness, chroma * cos(angle), chroma * sin(angle), 1f, ColorSpaces.Oklab).convert(ColorSpaces.Srgb)
}

/** Builds every role from fixed lightness steps, so contrast does not depend on the hue. */
fun tintedColorScheme(seed: Seed, dark: Boolean): ColorScheme {
    val hue = atan2(seed.y, seed.x) * 180f / PI.toFloat()
    val strength = min(1f, hypot(seed.x, seed.y))
    fun tone(lightness: Float, chroma: Float) = oklch(lightness, chroma * strength, hue)

    return if (dark) darkColorScheme(
        primary = tone(.83f, .095f), onPrimary = tone(.26f, .08f),
        primaryContainer = tone(.38f, .1f), onPrimaryContainer = tone(.93f, .045f),
        inversePrimary = tone(.45f, .15f),
        secondary = tone(.8f, .05f), onSecondary = tone(.26f, .04f),
        secondaryContainer = tone(.34f, .045f), onSecondaryContainer = tone(.93f, .025f),
        tertiary = tone(.83f, .07f), onTertiary = tone(.26f, .06f),
        tertiaryContainer = tone(.38f, .07f), onTertiaryContainer = tone(.93f, .035f),
        background = tone(.165f, .014f), onBackground = tone(.93f, .012f),
        surface = tone(.165f, .014f), onSurface = tone(.93f, .012f),
        surfaceVariant = tone(.285f, .026f), onSurfaceVariant = tone(.79f, .022f),
        surfaceTint = tone(.83f, .095f),
        surfaceDim = tone(.165f, .014f), surfaceBright = tone(.32f, .026f),
        surfaceContainerLowest = tone(.14f, .012f), surfaceContainerLow = tone(.185f, .016f),
        surfaceContainer = tone(.2f, .017f), surfaceContainerHigh = tone(.235f, .021f),
        surfaceContainerHighest = tone(.285f, .026f),
        inverseSurface = tone(.93f, .012f), inverseOnSurface = tone(.2f, .02f),
        outline = tone(.62f, .025f), outlineVariant = tone(.4f, .02f),
    ) else lightColorScheme(
        primary = tone(.45f, .15f), onPrimary = Color.White,
        primaryContainer = tone(.88f, .075f), onPrimaryContainer = tone(.29f, .09f),
        inversePrimary = tone(.83f, .095f),
        secondary = tone(.46f, .06f), onSecondary = Color.White,
        secondaryContainer = tone(.9f, .04f), onSecondaryContainer = tone(.3f, .04f),
        tertiary = tone(.45f, .1f), onTertiary = Color.White,
        tertiaryContainer = tone(.9f, .055f), onTertiaryContainer = tone(.29f, .07f),
        background = tone(.985f, .007f), onBackground = tone(.2f, .02f),
        surface = tone(.985f, .007f), onSurface = tone(.2f, .02f),
        surfaceVariant = tone(.91f, .024f), onSurfaceVariant = tone(.42f, .03f),
        surfaceTint = tone(.45f, .15f),
        surfaceDim = tone(.88f, .02f), surfaceBright = tone(.985f, .007f),
        surfaceContainerLowest = Color.White, surfaceContainerLow = tone(.972f, .01f),
        surfaceContainer = tone(.962f, .012f), surfaceContainerHigh = tone(.94f, .018f),
        surfaceContainerHighest = tone(.91f, .024f),
        inverseSurface = tone(.27f, .02f), inverseOnSurface = tone(.96f, .01f),
        outline = tone(.56f, .025f), outlineVariant = tone(.8f, .02f),
    )
}

/** The dominant tint of a poster. Grey posters give a weak seed and so a nearly neutral scheme. */
fun Bitmap.seed(): Seed {
    val bins = Array(24) { Offset.Zero }
    var total = 0f
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    for (pixel in pixels) {
        val lab = Color(pixel).convert(ColorSpaces.Oklab)
        val tint = Offset(lab.green, lab.blue)
        val chroma = tint.getDistance()
        // Near-black and near-white pixels have a hue in numbers only.
        if (lab.red !in .2f..(.95f) || chroma < .03f) continue
        val bin = ((atan2(tint.y, tint.x) / (2 * PI) + 1) * bins.size).toInt() % bins.size
        bins[bin] += tint
        total += chroma
    }
    val strongest = bins.maxBy { it.getDistanceSquared() }
    if (total == 0f || strongest == Offset.Zero) return Offset.Zero
    // Full strength once coloured pixels average 5% chroma over the whole poster.
    val strength = min(1f, total / pixels.size / .05f)
    return strongest / strongest.getDistance() * strength
}
