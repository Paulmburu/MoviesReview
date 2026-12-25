package tk.paulmburu.moviesreview.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

data class Settings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val wallpaperColors: Boolean = false,
    /** ISO 3166-1 country for cinema listings, age ratings and watch providers. */
    val region: String = deviceRegion(),
)

private fun deviceRegion() = Locale.getDefault().country.ifBlank { "US" }

@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { saved ->
        Settings(
            theme = ThemeChoice.entries.find { it.name == saved[THEME] } ?: ThemeChoice.SYSTEM,
            wallpaperColors = saved[WALLPAPER] ?: false,
            region = saved[REGION] ?: deviceRegion(),
        )
    }.distinctUntilChanged()

    val region: Flow<String> = settings.map { it.region }.distinctUntilChanged()

    suspend fun currentRegion() = region.first()

    suspend fun setTheme(theme: ThemeChoice) { store.edit { it[THEME] = theme.name } }
    suspend fun setWallpaperColors(on: Boolean) { store.edit { it[WALLPAPER] = on } }
    suspend fun setRegion(region: String) { store.edit { it[REGION] = region } }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val WALLPAPER = booleanPreferencesKey("wallpaper_colors")
        val REGION = stringPreferencesKey("region")
    }
}
