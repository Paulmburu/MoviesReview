package tk.paulmburu.moviesreview.ui.overview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import dagger.android.support.DaggerFragment
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.viewmodels.ViewModelProviderFactory
import javax.inject.Inject

class OverviewFragment : DaggerFragment() {
    @Inject lateinit var providerFactory: ViewModelProviderFactory
    private val viewModel by lazy {
        ViewModelProvider(this, providerFactory)[OverviewViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState?.getString("category") == MovieCategory.UPCOMING.name) {
            viewModel.select(MovieCategory.UPCOMING)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("category", viewModel.state.value?.category?.name)
        super.onSaveInstanceState(outState)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            id = R.id.overview_compose_view
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MoviesTheme {
                    BrowseScreen(
                        viewModel = viewModel,
                        onMovieClick = { movie ->
                            findNavController().navigate(
                                OverviewFragmentDirections.actionOverviewFragmentToDetailFragment(movie)
                            )
                        }
                    )
                }
            }
        }
    }
}
