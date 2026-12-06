package tk.paulmburu.moviesreview.ui.details

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import dagger.android.support.DaggerFragment
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme

class DetailFragment : DaggerFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val movie = DetailFragmentArgs.fromBundle(requireArguments()).selectedMovie
        return ComposeView(requireContext()).apply {
            id = R.id.detail_compose_view
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MoviesTheme { DetailScreen(movie) { findNavController().navigateUp() } }
            }
        }
    }
}
