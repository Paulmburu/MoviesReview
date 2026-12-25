package tk.paulmburu.moviesreview.ui.theme

import android.os.Build
import androidx.collection.LruCache
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tk.paulmburu.moviesreview.data.ThemeChoice
import tk.paulmburu.moviesreview.ui.common.posterUrl

private val LocalDarkTheme = staticCompositionLocalOf { false }

/** Android's own condensed face, so the app ships no font files. */
private val Condensed = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Black),
)

private val AppTypography = Typography().run {
    fun TextStyle.title() = copy(fontFamily = Condensed, fontWeight = FontWeight.Black)
    copy(
        displayLarge = displayLarge.title(), displayMedium = displayMedium.title(), displaySmall = displaySmall.title(),
        headlineLarge = headlineLarge.title(), headlineMedium = headlineMedium.title(), headlineSmall = headlineSmall.title(),
        titleLarge = titleLarge.title(),
    )
}

@Composable
fun isDark(choice: ThemeChoice) = when (choice) {
    ThemeChoice.SYSTEM -> isSystemInDarkTheme()
    ThemeChoice.LIGHT -> false
    ThemeChoice.DARK -> true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoviesTheme(dark: Boolean = isSystemInDarkTheme(), wallpaperColors: Boolean = false, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = remember(dark, wallpaperColors, context) {
        when {
            !wallpaperColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> tintedColorScheme(CrimsonSeed, dark)
            dark -> dynamicDarkColorScheme(context)
            else -> dynamicLightColorScheme(context)
        }
    }
    CompositionLocalProvider(LocalDarkTheme provides dark, LocalStarColor provides starColor(dark)) {
        MaterialExpressiveTheme(colors, MotionScheme.expressive(), typography = AppTypography, content = content)
    }
}

private val posterSeeds = LruCache<String, Seed>(200)

/** Tints [content] with the main colour of a poster. Keeps the app's colours until the poster is known. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PosterTheme(posterPath: String?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var seed by remember(posterPath) { mutableStateOf(posterPath?.let(posterSeeds::get)) }
    LaunchedEffect(posterPath) {
        if (posterPath == null || seed != null) return@LaunchedEffect
        val request = ImageRequest.Builder(context).data(posterUrl(posterPath)).size(48).allowHardware(false).build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return@LaunchedEffect
        seed = withContext(Dispatchers.Default) { result.image.toBitmap().seed() }.also { posterSeeds.put(posterPath, it) }
    }
    val dark = LocalDarkTheme.current
    val tint by animateOffsetAsState(seed ?: CrimsonSeed, MaterialTheme.motionScheme.slowEffectsSpec(), label = "tint")
    MaterialExpressiveTheme(
        colorScheme = if (seed == null) MaterialTheme.colorScheme else remember(tint, dark) { tintedColorScheme(tint, dark) },
        content = content,
    )
}
