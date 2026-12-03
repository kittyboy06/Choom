package com.choom.app.core.di

import android.content.Context
import androidx.room.Room
import com.choom.app.core.database.ChoomDatabase
import com.choom.app.core.database.dao.QueueDao
import com.choom.app.core.database.dao.SourceDao
import com.choom.app.core.database.dao.TrackDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideChoomDatabase(
        @ApplicationContext context: Context
    ): ChoomDatabase = Room.databaseBuilder(
        context,
        ChoomDatabase::class.java,
        ChoomDatabase.DATABASE_NAME
    )
        .addMigrations(ChoomDatabase.MIGRATION_1_2, ChoomDatabase.MIGRATION_2_3)
        .build()

    @Provides
    fun provideTrackDao(database: ChoomDatabase): TrackDao = database.trackDao()

    @Provides
    fun provideSourceDao(database: ChoomDatabase): SourceDao = database.sourceDao()

    @Provides
    fun provideQueueDao(database: ChoomDatabase): QueueDao = database.queueDao()
}
