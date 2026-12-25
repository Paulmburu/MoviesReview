package tk.paulmburu.moviesreview.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import tk.paulmburu.moviesreview.database.MovieDao
import tk.paulmburu.moviesreview.database.MoviesDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun movieDao(@ApplicationContext context: Context): MovieDao =
        Room.databaseBuilder(context, MoviesDatabase::class.java, MoviesDatabase.NAME)
            .addMigrations(*MoviesDatabase.MIGRATIONS)
            .build()
            .movieDao

    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}
