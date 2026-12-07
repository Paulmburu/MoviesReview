package tk.paulmburu.moviesreview.ui.theme

import android.app.Activity
import androidx.core.view.WindowCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val light = lightColorScheme(
    primary = Color(0xFF51483D),
    primaryContainer = Color(0xFFEAE1D0),
    onPrimaryContainer = Color(0xFF302A22),
    secondary = Color(0xFF776B5E),
    secondaryContainer = Color(0xFFE9E2D7),
    onSecondaryContainer = Color(0xFF332D26),
    background = Color(0xFFF7F5F0),
    surface = Color(0xFFFFFDF8),
    surfaceVariant = Color(0xFFEDE9E1),
    surfaceContainerLow = Color(0xFFF4F1EA),
    surfaceContainer = Color(0xFFEFECE5),
    surfaceContainerHigh = Color(0xFFEAE6DE),
    surfaceContainerHighest = Color(0xFFE5E1D9),
    onBackground = Color(0xFF222321),
    onSurface = Color(0xFF222321),
    onSurfaceVariant = Color(0xFF5D5C57),
    outline = Color(0xFF8A8982)
)
private val dark = darkColorScheme(
    primary = Color(0xFFE0BE79),
    primaryContainer = Color(0xFF4B4030),
    onPrimaryContainer = Color(0xFFF7E5C2),
    secondary = Color(0xFFC7B79B),
    secondaryContainer = Color(0xFF403A30),
    onSecondaryContainer = Color(0xFFF2DFC0),
    background = Color(0xFF151718),
    surface = Color(0xFF202325),
    surfaceVariant = Color(0xFF303436),
    surfaceContainerLow = Color(0xFF202325),
    surfaceContainer = Color(0xFF272A2B),
    surfaceContainerHigh = Color(0xFF2D3031),
    surfaceContainerHighest = Color(0xFF343738),
    onBackground = Color(0xFFF1EFE9),
    onSurface = Color(0xFFF1EFE9),
    onSurfaceVariant = Color(0xFFC8C4BA),
    outline = Color(0xFF979187)
)
private val type = Typography(
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Medium),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun MoviesTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    val colors = if (darkTheme) dark else light
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
