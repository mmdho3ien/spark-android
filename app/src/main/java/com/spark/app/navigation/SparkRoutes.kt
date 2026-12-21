package com.spark.app.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Kotlin Serialization navigation destinations for Spark.
 */
sealed interface SparkRoute

@Serializable
data object AuthRoute : SparkRoute

@Serializable
data object TodayRoute : SparkRoute

@Serializable
data object StudyRoute : SparkRoute

@Serializable
data class ExamDetailRoute(val examId: String) : SparkRoute

@Serializable
data object FocusTimerRoute : SparkRoute

@Serializable
data object ProjectsRoute : SparkRoute

@Serializable
data class ProjectDetailRoute(val projectId: String) : SparkRoute

@Serializable
data object ProgressRoute : SparkRoute

@Serializable
data object SettingsRoute : SparkRoute
