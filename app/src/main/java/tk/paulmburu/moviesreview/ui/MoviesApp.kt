package tk.paulmburu.moviesreview.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.ui.browse.BrowseScreen
import tk.paulmburu.moviesreview.ui.common.LocalAnimatedScope
import tk.paulmburu.moviesreview.ui.common.LocalSharedTransition
import tk.paulmburu.moviesreview.ui.common.Message
import tk.paulmburu.moviesreview.ui.film.CollectionScreen
import tk.paulmburu.moviesreview.ui.film.FilmLinks
import tk.paulmburu.moviesreview.ui.film.FilmScreen
import tk.paulmburu.moviesreview.ui.film.PersonScreen
import tk.paulmburu.moviesreview.ui.search.SearchScreen
import tk.paulmburu.moviesreview.ui.settings.SettingsScreen
import tk.paulmburu.moviesreview.ui.watchlist.WatchlistScreen

private enum class Tab(val route: Any, @StringRes val label: Int, val icon: ImageVector) {
    BROWSE(Browse, R.string.browse, Icons.Rounded.LocalMovies),
    SEARCH(Search(), R.string.search, Icons.Rounded.Search),
    WATCHLIST(Watchlist, R.string.watchlist, Icons.Rounded.Bookmarks),
    SETTINGS(Settings, R.string.settings, Icons.Rounded.Settings),
}

private val BarHeight = 80.dp

/**
 * Phones get one stack and a bottom bar. From 600 dp the bar becomes a rail, and from 840 dp films
 * open in a second pane beside the list.
 */
@Composable
fun MoviesApp(savedCount: Int) {
    val main = rememberNavController()
    val side = rememberNavController()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))) {
            val rail = maxWidth >= 600.dp
            val twoPanes = maxWidth >= 840.dp
            val entry by main.currentBackStackEntryAsState()
            val tab = Tab.entries.find { entry?.destination?.hasRoute(it.route::class) == true }
            val insets = WindowInsets.systemBars.asPaddingValues()
            val tabPadding = PaddingValues(
                top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding() + if (rail) 0.dp else BarHeight,
            )
            val openGenre: (Int) -> Unit = { main.navigate(Search(genreId = it)) }

            Row(Modifier.fillMaxSize()) {
                if (rail) AppRail(tab, savedCount) { main.openTab(it) }
                Pane(main, Browse, Modifier.weight(if (twoPanes) .45f else 1f)) {
                    val open: (Detail) -> Unit = { page ->
                        if (twoPanes) side.navigate(page) { popUpTo<NoSelection>() } else main.navigate(page)
                    }
                    tabs(tabPadding, open, { main.navigate(Search(query = it)) }) { main.openTab(it) }
                    details(main, openGenre)
                }
                if (twoPanes) Pane(side, NoSelection, Modifier.weight(.55f)) {
                    page<NoSelection> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Message(
                                Icons.Rounded.LocalMovies, stringResource(R.string.choose_film), stringResource(R.string.choose_film_body), null, {},
                            )
                        }
                    }
                    details(side, openGenre)
                }
            }
            if (!rail) AnimatedVisibility(
                tab != null || entry == null, Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it }, exit = slideOutVertically { it },
            ) { AppBar(tab, savedCount) { main.openTab(it) } }

            // Unfolding or rotating moves the open page to the pane that now shows such pages.
            LaunchedEffect(twoPanes) {
                if (twoPanes) main.currentBackStackEntry?.detail()?.let { page ->
                    while (main.currentBackStackEntry?.detail() != null && main.popBackStack()) Unit
                    side.navigate(page) { popUpTo<NoSelection>() }
                } else side.currentBackStackEntry?.detail()?.let { page ->
                    side.popBackStack<NoSelection>(inclusive = false)
                    main.navigate(page)
                }
            }
        }
    }
}

private fun NavBackStackEntry.detail(): Detail? = when {
    destination.hasRoute<Film>() -> toRoute<Film>()
    destination.hasRoute<Person>() -> toRoute<Person>()
    destination.hasRoute<Collection>() -> toRoute<Collection>()
    else -> null
}

private fun NavHostController.openTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** A stack of pages whose posters move between them. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Pane(nav: NavHostController, start: Any, modifier: Modifier, pages: NavGraphBuilder.() -> Unit) {
    SharedTransitionLayout(modifier.fillMaxHeight()) {
        CompositionLocalProvider(LocalSharedTransition provides this) {
            NavHost(
                nav, start, Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(220, 60)) + scaleIn(tween(300, 60), .95f) },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(200)) + scaleOut(tween(300), .9f) },
                builder = pages,
            )
        }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.page(crossinline content: @Composable (NavBackStackEntry) -> Unit) =
    composable<T> { entry -> CompositionLocalProvider(LocalAnimatedScope provides this) { content(entry) } }

/** A page that scrolls behind the status bar, with a shade that keeps the clock and icons readable. */
private inline fun <reified T : Any> NavGraphBuilder.tab(crossinline content: @Composable () -> Unit) = page<T> {
    Box {
        content()
        Spacer(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background.copy(alpha = .85f))
        )
    }
}

private fun NavGraphBuilder.tabs(padding: PaddingValues, open: (Detail) -> Unit, searchFor: (String) -> Unit, openTab: (Tab) -> Unit) {
    tab<Browse> { BrowseScreen(padding, { movie, key -> open(movie.route(key)) }, { openTab(Tab.SEARCH) }) }
    tab<Search> { SearchScreen(padding, { movie, key -> open(movie.route(key)) }, { open(Person(it)) }) }
    tab<Watchlist> {
        WatchlistScreen(
            padding,
            onOpen = { film, key ->
                // Films saved by the oldest versions have no TMDB id, so look them up by title.
                if (film.tmdbId == null) searchFor(film.title) else open(Film(film.tmdbId, film.title, film.posterPath, key))
            },
            onBrowse = { openTab(Tab.BROWSE) },
        )
    }
    tab<Settings> { SettingsScreen(padding) }
}

private fun NavGraphBuilder.details(nav: NavHostController, openGenre: (Int) -> Unit) {
    val back: () -> Unit = { nav.popBackStack() }
    fun links() = FilmLinks(
        back = back.takeIf { nav.previousBackStackEntry?.destination?.hasRoute<NoSelection>() != true },
        film = { movie, key -> nav.navigate(movie.route(key)) },
        person = { nav.navigate(Person(it)) },
        collection = { nav.navigate(Collection(it.id, it.name)) },
        genre = { openGenre(it.id) },
    )
    page<Film> { FilmScreen(links()) }
    page<Person> { PersonScreen(links()) }
    page<Collection> { CollectionScreen(links()) }
}

private fun Movie.route(sharedKey: String) = Film(id, title, posterPath, sharedKey)

// Shrinks instead of wrapping: "Watchlist" would break mid-word at the largest text sizes.
@Composable
private fun TabLabel(tab: Tab) = Text(
    stringResource(tab.label), Modifier.padding(horizontal = 2.dp), maxLines = 1, softWrap = false,
    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = LocalTextStyle.current.fontSize),
)

@Composable
private fun TabIcon(tab: Tab, savedCount: Int) {
    BadgedBox({ if (tab == Tab.WATCHLIST && savedCount > 0) Badge { Text("$savedCount") } }) { Icon(tab.icon, null) }
}

@Composable
private fun AppBar(selected: Tab?, savedCount: Int, onOpen: (Tab) -> Unit) = NavigationBar {
    Tab.entries.forEach { tab ->
        NavigationBarItem(tab == selected, { onOpen(tab) }, { TabIcon(tab, savedCount) }, label = { TabLabel(tab) })
    }
}

@Composable
private fun AppRail(selected: Tab?, savedCount: Int, onOpen: (Tab) -> Unit) = NavigationRail(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
) {
    Tab.entries.forEach { tab ->
        NavigationRailItem(tab == selected, { onOpen(tab) }, { TabIcon(tab, savedCount) }, label = { TabLabel(tab) })
    }
}
