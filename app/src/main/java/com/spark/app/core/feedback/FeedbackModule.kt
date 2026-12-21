package com.spark.app.core.feedback

import com.spark.app.data.local.SparkPreferences
import com.spark.app.data.local.SparkPreferencesDataStore
import com.spark.app.data.local.WidgetSnapshotStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FeedbackModule {

    @Binds
    @Singleton
    abstract fun bindFeedbackController(
        impl: AndroidFeedbackController,
    ): FeedbackController

    @Binds
    @Singleton
    abstract fun bindSparkPreferences(
        impl: SparkPreferencesDataStore,
    ): SparkPreferences

    @Binds
    @Singleton
    abstract fun bindWidgetSnapshotStore(
        impl: SparkPreferencesDataStore,
    ): WidgetSnapshotStore
}
