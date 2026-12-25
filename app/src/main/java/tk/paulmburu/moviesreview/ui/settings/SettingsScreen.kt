package tk.paulmburu.moviesreview.ui.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tk.paulmburu.moviesreview.BuildConfig
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.data.Settings
import tk.paulmburu.moviesreview.data.SettingsRepository
import tk.paulmburu.moviesreview.data.ThemeChoice
import tk.paulmburu.moviesreview.ui.common.ChoiceButtons
import tk.paulmburu.moviesreview.ui.common.SectionTitle
import tk.paulmburu.moviesreview.ui.common.openLink
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

private const val SOURCE_URL = "https://github.com/Paulmburu/MoviesReview"

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<Settings> = repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    fun setTheme(theme: ThemeChoice) { viewModelScope.launch { repository.setTheme(theme) } }
    fun setWallpaperColors(on: Boolean) { viewModelScope.launch { repository.setWallpaperColors(on) } }
    fun setRegion(region: String) { viewModelScope.launch { repository.setRegion(region) } }
}

@Composable
fun SettingsScreen(contentPadding: PaddingValues, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsContent(settings, contentPadding, viewModel::setTheme, viewModel::setWallpaperColors, viewModel::setRegion)
}

@Composable
fun SettingsContent(
    settings: Settings,
    contentPadding: PaddingValues,
    onTheme: (ThemeChoice) -> Unit,
    onWallpaperColors: (Boolean) -> Unit,
    onRegion: (String) -> Unit,
) {
    val context = LocalContext.current
    var choosingCountry by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.settings), Modifier.semantics { heading() }, style = MaterialTheme.typography.displayMedium)

        SectionTitle(stringResource(R.string.theme))
        ChoiceButtons(
            listOf(
                ThemeChoice.SYSTEM to stringResource(R.string.theme_system),
                ThemeChoice.LIGHT to stringResource(R.string.theme_light),
                ThemeChoice.DARK to stringResource(R.string.theme_dark),
            ),
            settings.theme, onTheme,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Row(
            Modifier.fillMaxWidth().toggleable(settings.wallpaperColors, role = Role.Switch, onValueChange = onWallpaperColors)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Labels(stringResource(R.string.wallpaper_colors), stringResource(R.string.wallpaper_colors_body), Modifier.weight(1f))
            Switch(settings.wallpaperColors, null)
        }

        SectionTitle(stringResource(R.string.country))
        Labels(
            countryName(settings.region), stringResource(R.string.country_body),
            Modifier.fillMaxWidth().clickable { choosingCountry = true }.padding(vertical = 8.dp),
        )

        SectionTitle(stringResource(R.string.about))
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME))
        Image(
            painterResource(R.drawable.tmdb_logo), stringResource(R.string.tmdb_logo), Modifier.width(132.dp),
            contentScale = ContentScale.FillWidth,
        )
        Text(stringResource(R.string.tmdb_notice), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.justwatch_notice), style = MaterialTheme.typography.bodyMedium)
        TextButton({ context.openLink(SOURCE_URL) }) { Text(stringResource(R.string.source_code)) }
    }
    if (choosingCountry) CountryDialog(settings.region, { onRegion(it); choosingCountry = false }) { choosingCountry = false }
}

@Composable
private fun Labels(title: String, body: String, modifier: Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun countryName(code: String) = Locale("", code).displayCountry.ifBlank { code }

@Composable
private fun CountryDialog(selected: String, onSelect: (String) -> Unit, onClose: () -> Unit) {
    val countries = remember { Locale.getISOCountries().map { it to countryName(it) }.sortedWith(compareBy(Collator.getInstance()) { it.second }) }
    var search by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.country)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(search, { search = it }, label = { Text(stringResource(R.string.country_search)) }, singleLine = true)
                LazyColumn(Modifier.heightIn(max = 360.dp).testTag("countries")) {
                    items(countries.filter { it.second.contains(search.trim(), ignoreCase = true) }, key = { it.first }) { (code, name) ->
                        Row(
                            Modifier.fillMaxWidth().selectable(code == selected, role = Role.RadioButton) { onSelect(code) }.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(code == selected, null)
                            Text(name)
                        }
                    }
                }
            }
        },
    )
}
