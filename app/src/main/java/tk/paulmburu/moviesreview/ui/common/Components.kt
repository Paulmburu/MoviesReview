package tk.paulmburu.moviesreview.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.PersonSummary
import tk.paulmburu.moviesreview.ui.theme.LocalStarColor
import java.text.NumberFormat

val PosterShape = RoundedCornerShape(18.dp)

fun imageUrl(path: String, size: String) = "https://image.tmdb.org/t/p/$size$path"
fun posterUrl(path: String) = imageUrl(path, "w342")

/** One decimal in the reader's own number format, or null for a film nobody has rated yet. */
fun ratingText(rating: Double): String? = if (rating <= 0) null else
    NumberFormat.getInstance().apply { minimumFractionDigits = 1; maximumFractionDigits = 1 }.format(rating)

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransition = compositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Moves a poster between the list it was tapped in and the film page. */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.sharedPoster(key: String?, shape: Shape): Modifier {
    val shared = LocalSharedTransition.current
    val animated = LocalAnimatedScope.current
    if (key.isNullOrEmpty() || shared == null || animated == null) return this
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Rect>()
    return with(shared) {
        this@sharedPoster.sharedElement(
            rememberSharedContentState(key),
            animated,
            boundsTransform = BoundsTransform { _, _ -> spec },
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

@Composable
fun PosterImage(path: String?, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        if (path == null) {
            Icon(Icons.Rounded.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(if (large) imageUrl(path, "w780") else posterUrl(path))
                    // The list's copy fills in until the large one arrives.
                    .apply { if (large) placeholderMemoryCacheKey(path) else memoryCacheKey(path) }
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun MovieCard(movie: Movie, origin: String, onOpen: (Movie, String) -> Unit, modifier: Modifier = Modifier) {
    val key = "$origin-${movie.id}"
    Column(
        modifier
            .clip(PosterShape)
            .clickable { onOpen(movie, key) }
            .testTag("movie_${movie.id}")
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PosterImage(movie.posterPath, Modifier.fillMaxWidth().aspectRatio(2 / 3f).sharedPoster(key, PosterShape).clip(PosterShape))
        Text(
            movie.title, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.labelLarge,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Rating(movie.rating, Modifier.padding(horizontal = 4.dp), fallback = movie.year)
    }
}

/** A star and the score, or [fallback] for a film without votes. */
@Composable
fun Rating(rating: Double, modifier: Modifier = Modifier, fallback: String = "") {
    val text = ratingText(rating)
    if (text == null) {
        if (fallback.isNotEmpty()) {
            Text(fallback, modifier, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val description = stringResource(R.string.rated, text)
    Row(modifier.clearAndSetSemantics { contentDescription = description }, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Star, null, Modifier.size(16.dp), tint = LocalStarColor.current)
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val portraitShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie6Sided, MaterialShapes.Puffy,
)

/** The same person always gets the same outline. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Portrait(id: Int, path: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(portraitShapes[id.mod(portraitShapes.size)].toShape())
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (path == null) Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        else AsyncImage(imageUrl(path, "w185"), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
fun PersonTile(person: PersonSummary, onOpen: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(PosterShape).clickable { onOpen(person.id) }.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Portrait(person.id, person.profilePath, 84.dp)
        Text(
            person.name, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Text(
            person.role, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Buttons that share one outline, for picking exactly one of a few options. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ChoiceButtons(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, (option, label) ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                modifier = Modifier.semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(label) }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
}

/** Fills the space of a failed or empty screen and says what to do next. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Message(
    icon: ImageVector, title: String, body: String?, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(112.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (body != null) Text(
            body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (action != null) Button(onAction) { Text(action) }
    }
}

@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = PosterShape) {
    val pulse by rememberInfiniteTransition(label = "skeleton")
        .animateFloat(.4f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier.clip(shape).drawBehind { drawRect(color, alpha = pulse) })
}

fun Context.openLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_browser, Toast.LENGTH_LONG).show()
    }
}

fun Context.share(text: String) {
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
}
