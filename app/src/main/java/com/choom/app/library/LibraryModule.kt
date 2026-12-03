package com.choom.app.library

import com.choom.app.domain.TrackReconciler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryModule {

    @Binds
    @Singleton
    abstract fun bindTrackReconciler(impl: DefaultTrackReconciler): TrackReconciler
}
