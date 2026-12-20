package com.spark.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.MinimalBottomBar
import com.spark.app.core.designsystem.components.SparkMascot
import com.spark.app.core.designsystem.components.SparkNavTab
import com.spark.app.feature.auth.AuthScreen
import com.spark.app.feature.progress.ProgressPlaceholderScreen
import com.spark.app.feature.projects.ProjectsPlaceholderScreen
import com.spark.app.feature.study.StudyPlaceholderScreen
import com.spark.app.feature.today.TodayPlaceholderScreen

@Composable
fun SparkNavHost(
    modifier: Modifier = Modifier,
    sessionViewModel: AppSessionViewModel = hiltViewModel(),
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        AppSessionState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(SparkTheme.colors.bgCanvas),
                contentAlignment = Alignment.Center,
            ) {
                SparkMascot(
                    mood = FlameMood.MORNING_CALM,
                    size = 96.dp,
                )
            }
        }

        AppSessionState.SignedOut -> {
            val authNavController = rememberNavController()
            NavHost(
                navController = authNavController,
                startDestination = AuthRoute,
                modifier = modifier.fillMaxSize(),
            ) {
                composable<AuthRoute> {
                    AuthScreen()
                }
            }
        }

        is AppSessionState.SignedIn -> {
            SignedInShell(
                state = state,
                onSignOut = sessionViewModel::signOut,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun SignedInShell(
    state: AppSessionState.SignedIn,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val selectedTab = when {
        currentDestination?.hasRoute<StudyRoute>() == true -> SparkNavTab.Study
        currentDestination?.hasRoute<ProjectsRoute>() == true -> SparkNavTab.Projects
        currentDestination?.hasRoute<ProgressRoute>() == true -> SparkNavTab.Progress
        else -> SparkNavTab.Today
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SparkTheme.colors.bgCanvas),
    ) {
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            composable<TodayRoute> {
                TodayPlaceholderScreen(
                    user = state.user,
                    profile = state.profile,
                    isInitializing = state.isInitializing,
                    initError = state.initError,
                    onSignOut = onSignOut,
                )
            }
            composable<StudyRoute> {
                StudyPlaceholderScreen()
            }
            composable<ProjectsRoute> {
                ProjectsPlaceholderScreen()
            }
            composable<ProgressRoute> {
                ProgressPlaceholderScreen()
            }
        }

        MinimalBottomBar(
            selectedTab = selectedTab,
            onTabSelected = { tab ->
                val destination: SparkRoute = when (tab) {
                    SparkNavTab.Today -> TodayRoute
                    SparkNavTab.Study -> StudyRoute
                    SparkNavTab.Projects -> ProjectsRoute
                    SparkNavTab.Progress -> ProgressRoute
                }
                navController.navigate(destination) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            },
        )
    }
}
