package com.spark.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.CelebrationOverlay
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.MinimalBottomBar
import com.spark.app.core.designsystem.components.SparkMascot
import com.spark.app.core.designsystem.components.SparkNavTab
import com.spark.app.core.designsystem.components.SparkSheetOverlayHost
import com.spark.app.feature.auth.AuthScreen
import com.spark.app.feature.progress.ProgressScreen
import com.spark.app.feature.projects.ProjectDetailScreen
import com.spark.app.feature.projects.ProjectsScreen
import com.spark.app.feature.projects.ProjectsViewModel
import com.spark.app.feature.settings.SettingsScreen
import com.spark.app.feature.study.ExamDetailScreen
import com.spark.app.feature.study.FocusTimerScreen
import com.spark.app.feature.study.StudyScreen
import com.spark.app.feature.study.StudyViewModel
import com.spark.app.feature.today.TodayScreen

@Composable
fun SparkNavHost(
    modifier: Modifier = Modifier,
    navigateToTodayTrigger: Int = 0,
    sessionViewModel: AppSessionViewModel = hiltViewModel(),
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val celebrationState by sessionViewModel.celebrationState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, sessionViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sessionViewModel.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SparkSheetOverlayHost(modifier = Modifier.fillMaxSize()) {
            when (sessionState) {
                AppSessionState.Loading -> {
                    Box(
                        modifier = Modifier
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
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable<AuthRoute> {
                            AuthScreen()
                        }
                    }
                }

                is AppSessionState.SignedIn -> {
                    SignedInShell(
                        onSignOut = sessionViewModel::signOut,
                        navigateToTodayTrigger = navigateToTodayTrigger,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Root in-window CelebrationOverlay (renders above screens & sheets, zero Dialog)
        CelebrationOverlay(
            event = celebrationState.activeEvent,
            remainingCount = celebrationState.remainingAfterActive,
            onDismiss = sessionViewModel::dismissCelebration,
        )
    }
}

@Composable
private fun SignedInShell(
    onSignOut: () -> Unit,
    navigateToTodayTrigger: Int,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    LaunchedEffect(navigateToTodayTrigger) {
        if (navigateToTodayTrigger > 0) {
            navController.navigate(TodayRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    val selectedTab = when {
        currentDestination?.hasRoute<StudyRoute>() == true ||
            currentDestination?.hasRoute<ExamDetailRoute>() == true ||
            currentDestination?.hasRoute<FocusTimerRoute>() == true -> SparkNavTab.Study
        currentDestination?.hasRoute<ProjectsRoute>() == true ||
            currentDestination?.hasRoute<ProjectDetailRoute>() == true -> SparkNavTab.Projects
        currentDestination?.hasRoute<ProgressRoute>() == true -> SparkNavTab.Progress
        else -> SparkNavTab.Today
    }
    val showBottomBar = currentDestination?.hasRoute<ExamDetailRoute>() != true &&
        currentDestination?.hasRoute<FocusTimerRoute>() != true &&
        currentDestination?.hasRoute<ProjectDetailRoute>() != true &&
        currentDestination?.hasRoute<SettingsRoute>() != true

    val navigateToSettings = {
        navController.navigate(SettingsRoute) {
            launchSingleTop = true
        }
    }

    val navigateToTab: (SparkNavTab) -> Unit = { tab ->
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
    }

    var isHomeDrawerOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SparkTheme.colors.bgCanvas),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            NavHost(
                navController = navController,
                startDestination = TodayRoute,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                composable<TodayRoute> {
                    TodayScreen(
                        onOpenDrawer = { isHomeDrawerOpen = true },
                        onOpenFocusTimer = {
                            navController.navigate(FocusTimerRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<StudyRoute> {
                    StudyScreen(
                        onOpenExamDetail = { examId ->
                            navController.navigate(ExamDetailRoute(examId = examId))
                        },
                        onOpenFocusTimer = {
                            navController.navigate(FocusTimerRoute)
                        },
                    )
                }
                composable<ExamDetailRoute> { entry ->
                    val route = entry.toRoute<ExamDetailRoute>()
                    val studyEntry = remember(entry) {
                        navController.getBackStackEntry<StudyRoute>()
                    }
                    val sharedStudyViewModel: StudyViewModel = hiltViewModel(studyEntry)
                    ExamDetailScreen(
                        examId = route.examId,
                        onNavigateBack = { navController.popBackStack() },
                        viewModel = sharedStudyViewModel,
                    )
                }
                composable<FocusTimerRoute> {
                    FocusTimerScreen(
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable<ProjectsRoute> {
                    ProjectsScreen(
                        onOpenProjectDetail = { projectId ->
                            navController.navigate(ProjectDetailRoute(projectId = projectId))
                        },
                    )
                }
                composable<ProjectDetailRoute> { entry ->
                    val route = entry.toRoute<ProjectDetailRoute>()
                    val projectsEntry = remember(entry) {
                        navController.getBackStackEntry<ProjectsRoute>()
                    }
                    val sharedProjectsViewModel: ProjectsViewModel = hiltViewModel(projectsEntry)
                    ProjectDetailScreen(
                        projectId = route.projectId,
                        onNavigateBack = { navController.popBackStack() },
                        viewModel = sharedProjectsViewModel,
                    )
                }
                composable<ProgressRoute> {
                    ProgressScreen(
                        onOpenSettings = navigateToSettings,
                    )
                }
                composable<SettingsRoute> {
                    SettingsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onSignOut = onSignOut,
                    )
                }
            }

            if (showBottomBar) {
                MinimalBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = navigateToTab,
                )
            }
        }

        // In-window Left Slide-Over Drawer (strictly Compose Foundation, zero Dialog)
        SparkHomeDrawer(
            isOpen = isHomeDrawerOpen,
            onDismiss = { isHomeDrawerOpen = false },
            onNavigateFocusTimer = {
                navController.navigate(FocusTimerRoute) {
                    launchSingleTop = true
                }
            },
            onNavigateProjects = { navigateToTab(SparkNavTab.Projects) },
            onNavigateProgress = { navigateToTab(SparkNavTab.Progress) },
            onSignOut = onSignOut,
        )
    }
}
