package com.spark.app.core.celebration

import com.spark.app.domain.engine.DefaultGamificationProgressTracker
import com.spark.app.domain.engine.GamificationProgressTracker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CelebrationModule {

    @Binds
    @Singleton
    abstract fun bindCelebrationDispatcher(
        impl: DefaultCelebrationDispatcher,
    ): CelebrationDispatcher

    @Binds
    @Singleton
    abstract fun bindGamificationProgressTracker(
        impl: DefaultGamificationProgressTracker,
    ): GamificationProgressTracker
}
