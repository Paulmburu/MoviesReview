package tk.paulmburu.moviesreview.di

import android.content.Context
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import androidx.room.Room
import dagger.Module
import dagger.Provides
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.database.MIGRATION_2_3
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class DatabaseModule {
    @Provides
    @Singleton
    fun provideRoomDatabase(@ApplicationContext context: Context): MoviesDatabase {
        return Room.databaseBuilder(context.applicationContext,
            MoviesDatabase::class.java,
            "movies")
            .addMigrations(MIGRATION_2_3)
            .build()
    }

}
