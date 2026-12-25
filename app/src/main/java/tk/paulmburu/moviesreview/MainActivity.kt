package tk.paulmburu.moviesreview

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import tk.paulmburu.moviesreview.data.MoviesRepository
import tk.paulmburu.moviesreview.data.SettingsRepository
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.ui.MoviesApp
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.ui.theme.isDark
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var moviesRepository: MoviesRepository
    private lateinit var update: InAppUpdate

    override fun onCreate(savedInstanceState: Bundle?) {
        var ready = false
        installSplashScreen().setKeepOnScreenCondition { !ready }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        update = InAppUpdate(this)
        update.check()
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(null)
            val savedCount by remember { moviesRepository.watchlist.map { saved -> saved.count { it.state == WatchState.WANT } } }
                .collectAsStateWithLifecycle(0)
            // The splash screen stays until the theme is known, so the app never flashes the wrong one.
            val current = settings ?: return@setContent
            val dark = isDark(current.theme)
            LaunchedEffect(dark) {
                ready = true
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
            }
            MoviesTheme(dark, current.wallpaperColors) { MoviesApp(savedCount) }
        }
    }

    override fun onResume() {
        super.onResume()
        update.resume()
    }
}
