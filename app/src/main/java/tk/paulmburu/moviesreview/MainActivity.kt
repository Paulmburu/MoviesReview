package tk.paulmburu.moviesreview

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType.IMMEDIATE
import com.google.android.play.core.install.model.UpdateAvailability
import androidx.appcompat.app.AppCompatActivity
import dagger.hilt.android.AndroidEntryPoint
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.database.watchlistKey
import tk.paulmburu.moviesreview.ui.about.AboutScreen
import tk.paulmburu.moviesreview.ui.details.DetailScreen
import tk.paulmburu.moviesreview.ui.overview.BrowseScreen
import tk.paulmburu.moviesreview.ui.overview.OverviewViewModel
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.ui.search.SearchScreen
import tk.paulmburu.moviesreview.ui.search.SearchViewModel
import tk.paulmburu.moviesreview.ui.watchlist.WatchStatus
import tk.paulmburu.moviesreview.ui.watchlist.WatchlistScreen
import tk.paulmburu.moviesreview.ui.watchlist.WatchlistViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import tk.paulmburu.moviesreview.database.WatchlistMovie

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var appUpdateManager: AppUpdateManager
    private val browseViewModel: OverviewViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()
    private val watchlistViewModel: WatchlistViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            MoviesTheme {
                val nav = rememberNavController()
                val searchState by searchViewModel.state.collectAsStateWithLifecycle()
                val watchlist by watchlistViewModel.movies.collectAsStateWithLifecycle(initialValue = emptyList())
                val openMovie: (Movie) -> Unit = { movie ->
                    nav.currentBackStackEntry?.savedStateHandle?.set("movie", movie)
                    nav.navigate("detail")
                }
                NavHost(navController = nav, startDestination = "browse") {
                    composable("browse") {
                        var selected by rememberSaveable { mutableStateOf<Movie?>(null) }
                        BackHandler(selected != null) { selected = null }
                        if (LocalConfiguration.current.screenWidthDp >= 840) {
                            Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                BrowseScreen(browseViewModel, { selected = it }, Modifier.weight(1f),
                                    { nav.navigate("search") }, { nav.navigate("watchlist") }, { nav.navigate("about") })
                                if (selected == null) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                                        Text("Select a movie to see its details", color = MaterialTheme.colorScheme.onSurface)
                                    }
                                } else {
                                    MovieDetails(selected!!, { selected = null }, watchlist, watchlistViewModel, Modifier.weight(1f))
                                }
                            }
                        } else if (selected != null) {
                            MovieDetails(selected!!, { selected = null }, watchlist, watchlistViewModel)
                        } else {
                            BrowseScreen(browseViewModel, { selected = it }, onSearch = { nav.navigate("search") }, onWatchlist = { nav.navigate("watchlist") }, onAbout = { nav.navigate("about") })
                        }
                    }
                    composable("search") { SearchScreen(searchViewModel, searchState, { nav.navigateUp() }, openMovie) }
                    composable("watchlist") {
                        WatchlistScreen(watchlist, { nav.navigateUp() }, openMovie, watchlistViewModel::remove)
                    }
                    composable("about") { AboutScreen { nav.navigateUp() } }
                    composable("detail") {
                        val movie = nav.previousBackStackEntry?.savedStateHandle?.get<Movie>("movie")
                        if (movie != null) MovieDetails(movie, { nav.navigateUp() }, watchlist, watchlistViewModel)
                    }
                }
            }
        }
        appUpdateManager = AppUpdateManagerFactory.create(this)
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(IMMEDIATE)) {
                appUpdateManager.startUpdateFlowForResult(info, IMMEDIATE, this, 12)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                appUpdateManager.startUpdateFlowForResult(info, IMMEDIATE, this, 12)
            }
        }
    }
}

@Composable
private fun MovieDetails(
    movie: Movie,
    onBack: () -> Unit,
    watchlist: List<WatchlistMovie>,
    viewModel: WatchlistViewModel,
    modifier: Modifier = Modifier
) {
    val status = watchlist.firstOrNull {
        it.movieKey == movie.watchlistKey() ||
            (it.tmdb_id == null && it.title == movie.title && it.release_date == movie.release_date)
    }?.state
        ?.let { runCatching { WatchStatus.valueOf(it) }.getOrNull() }
    DetailScreen(movie, onBack, modifier, status, { viewModel.save(movie, it) }, { viewModel.remove(movie) })
}
