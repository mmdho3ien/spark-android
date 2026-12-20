package com.spark.app.data.repository

import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.DayRolloverExecutor
import com.spark.app.domain.repository.GamificationRepository
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.RoutineRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        impl: FirestoreUserProfileRepository,
    ): UserProfileRepository

    @Binds
    @Singleton
    abstract fun bindDailyLogRepository(
        impl: FirestoreDailyLogRepository,
    ): DailyLogRepository

    @Binds
    @Singleton
    abstract fun bindTodayTaskRepository(
        impl: FirestoreTodayTaskRepository,
    ): TodayTaskRepository

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(
        impl: FirestoreRoutineRepository,
    ): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindStudyRepository(
        impl: FirestoreStudyRepository,
    ): StudyRepository

    @Binds
    @Singleton
    abstract fun bindProjectRepository(
        impl: FirestoreProjectRepository,
    ): ProjectRepository

    @Binds
    @Singleton
    abstract fun bindGamificationRepository(
        impl: FirestoreGamificationRepository,
    ): GamificationRepository

    @Binds
    @Singleton
    abstract fun bindDayRolloverExecutor(
        impl: FirestoreDayRolloverExecutor,
    ): DayRolloverExecutor
}
