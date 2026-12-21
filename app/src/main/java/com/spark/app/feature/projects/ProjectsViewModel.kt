package com.spark.app.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.GamificationAction
import com.spark.app.domain.engine.GamificationProgressTracker
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.ProjectTask
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.feature.today.TodayTaskSyncDelegate
import com.spark.app.widget.WidgetStateUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * MVI ViewModel for the Work & Projects Hub (T5.1 + T5.2).
 * Coordinates Project CRUD, flat S/M/L task management (+15/+40/+90 XP),
 * bidirectional `+ Today` / `In Today` sync via [TodayTaskSyncDelegate],
 * the strictly idempotent `+150 XP` Project Clear Bonus, and cross-feature gamification tracking.
 */
@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val projectRepository: ProjectRepository,
    private val todayTaskRepository: TodayTaskRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val userProfileRepository: UserProfileRepository,
    private val clockProvider: ClockProvider,
    private val streakEngine: StreakEngine,
    private val xpRankEngine: XpRankEngine,
    private val taskSyncDelegate: TodayTaskSyncDelegate,
    private val feedbackController: FeedbackController,
    private val gamificationTracker: GamificationProgressTracker,
    private val widgetStateUpdater: WidgetStateUpdater,
) : ViewModel() {

    private data class ProjectsSessionData(
        val user: AuthUser,
        val profile: UserProfile?,
        val dailyLog: DailyLog?,
        val projects: List<Project>,
        val todayTasks: List<TodayTask>,
    )

    private data class ProjectsControlState(
        val completedSectionExpanded: Boolean = true,
        val projectEditorDraft: ProjectEditorDraft? = null,
        val quickAddTaskDraft: QuickAddProjectTaskDraft = QuickAddProjectTaskDraft(),
        val bannerMessage: ProjectBannerMessage? = null,
    )

    private val controlState = MutableStateFlow(ProjectsControlState())
    private val bannerIdCounter = AtomicLong(1L)

    private var latestSession: ProjectsSessionData? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sessionFlow = authManager.currentUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf<ProjectsSessionData?>(null)
        } else {
            val today = clockProvider.today()
            combine(
                userProfileRepository.observeProfile(user.uid).catch { emit(null) },
                dailyLogRepository.observeDailyLog(user.uid, today).catch { emit(null) },
                projectRepository.observeProjects(user.uid).catch { emit(emptyList()) },
                todayTaskRepository.observeTodayTasks(user.uid, today).catch { emit(emptyList()) },
            ) { profile, dailyLog, projects, todayTasks ->
                ProjectsSessionData(
                    user = user,
                    profile = profile,
                    dailyLog = dailyLog,
                    projects = projects,
                    todayTasks = todayTasks,
                )
            }
        }
    }

    val uiState: StateFlow<ProjectsUiState> = combine(
        sessionFlow,
        controlState,
    ) { session, control ->
        latestSession = session
        val today = clockProvider.today()
        if (session == null) {
            ProjectsUiState(
                isLoading = true,
                today = today,
                completedSectionExpanded = control.completedSectionExpanded,
                projectEditorDraft = control.projectEditorDraft,
                quickAddTaskDraft = control.quickAddTaskDraft,
                bannerMessage = control.bannerMessage,
            )
        } else {
            buildUiState(session = session, control = control, today = today)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProjectsUiState(isLoading = true, today = clockProvider.today()),
    )

    private fun buildUiState(
        session: ProjectsSessionData,
        control: ProjectsControlState,
        today: LocalDate,
    ): ProjectsUiState {
        val projectCards = session.projects.map { project ->
            val totalCount = project.tasks.size
            val completedCount = project.tasks.count { it.isCompleted }
            val isFullyCompleted = totalCount > 0 && completedCount == totalCount
            val progressFraction = if (totalCount > 0) {
                (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val (deadlineLabel, deadlineTier) = formatProjectDeadline(
                deadline = project.deadline,
                today = today,
                isCompleted = isFullyCompleted,
            )
            val taskUiStates = project.tasks
                .sortedBy { it.isCompleted }
                .map { task ->
                    val isPinned = taskSyncDelegate.findLinkedTodayTask(
                        projectId = project.id,
                        task = task,
                        todayTasks = session.todayTasks,
                    ) != null
                    ProjectTaskUiState(
                        task = task,
                        isPinnedToday = isPinned,
                        xpValue = xpRankEngine.taskBaseXp(task.size),
                    )
                }

            ProjectCardUiState(
                project = project,
                completedCount = completedCount,
                totalCount = totalCount,
                progressFraction = progressFraction,
                isFullyCompleted = isFullyCompleted,
                deadlineLabel = deadlineLabel,
                deadlineTier = deadlineTier,
                tasks = taskUiStates,
            )
        }

        val activeProjects = projectCards
            .filterNot { it.isFullyCompleted }
            .sortedWith(
                compareBy<ProjectCardUiState> { it.project.deadline == null }
                    .thenBy { it.project.deadline ?: LocalDate.MAX }
                    .thenBy { it.project.title.lowercase() },
            )

        val completedProjects = projectCards
            .filter { it.isFullyCompleted }
            .sortedBy { it.project.title.lowercase() }

        return ProjectsUiState(
            isLoading = false,
            today = today,
            activeProjects = activeProjects,
            completedProjects = completedProjects,
            completedSectionExpanded = control.completedSectionExpanded,
            projectEditorDraft = control.projectEditorDraft,
            quickAddTaskDraft = control.quickAddTaskDraft,
            bannerMessage = control.bannerMessage,
        )
    }

    // region Section & Banner Controls

    fun toggleCompletedSection() {
        controlState.update { it.copy(completedSectionExpanded = !it.completedSectionExpanded) }
    }

    fun dismissBanner() {
        controlState.update { it.copy(bannerMessage = null) }
    }

    // endregion

    // region T5.1 — Project CRUD

    fun openCreateProjectSheet() {
        controlState.update { it.copy(projectEditorDraft = ProjectEditorDraft()) }
    }

    fun openEditProjectSheet(project: Project) {
        val today = clockProvider.today()
        val hasDeadline = project.deadline != null
        val daysOffset = if (project.deadline != null) {
            ChronoUnit.DAYS.between(today, project.deadline).toInt().coerceIn(MIN_DEADLINE_OFFSET_DAYS, MAX_DEADLINE_OFFSET_DAYS)
        } else {
            DEFAULT_DEADLINE_OFFSET_DAYS
        }
        controlState.update {
            it.copy(
                projectEditorDraft = ProjectEditorDraft(
                    editingProjectId = project.id,
                    title = project.title,
                    colorKey = project.colorKey,
                    hasDeadline = hasDeadline,
                    deadlineDaysFromToday = daysOffset,
                ),
            )
        }
    }

    fun dismissProjectEditorSheet() {
        controlState.update { it.copy(projectEditorDraft = null) }
    }

    fun updateProjectEditorTitle(title: String) {
        controlState.update { state ->
            state.copy(projectEditorDraft = state.projectEditorDraft?.copy(title = title))
        }
    }

    fun updateProjectEditorColor(colorKey: String) {
        controlState.update { state ->
            state.copy(projectEditorDraft = state.projectEditorDraft?.copy(colorKey = colorKey))
        }
    }

    fun updateProjectEditorHasDeadline(enabled: Boolean) {
        controlState.update { state ->
            val current = state.projectEditorDraft ?: return@update state
            val nextOffset = if (enabled && current.deadlineDaysFromToday < 0) {
                DEFAULT_DEADLINE_OFFSET_DAYS
            } else {
                current.deadlineDaysFromToday
            }
            state.copy(
                projectEditorDraft = current.copy(
                    hasDeadline = enabled,
                    deadlineDaysFromToday = nextOffset,
                ),
            )
        }
    }

    fun updateProjectEditorDeadlineDays(days: Int) {
        val clamped = days.coerceIn(MIN_DEADLINE_OFFSET_DAYS, MAX_DEADLINE_OFFSET_DAYS)
        controlState.update { state ->
            state.copy(
                projectEditorDraft = state.projectEditorDraft?.copy(
                    hasDeadline = true,
                    deadlineDaysFromToday = clamped,
                ),
            )
        }
    }

    fun submitProjectEditor() {
        val session = latestSession ?: return
        val draft = controlState.value.projectEditorDraft ?: return
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) return

        val today = clockProvider.today()
        val resolvedDeadline = draft.resolveDeadline(today)
        val existingProject = draft.editingProjectId?.let { editId ->
            session.projects.firstOrNull { it.id == editId }
        }

        val projectToSave = if (existingProject != null) {
            existingProject.copy(
                title = trimmedTitle,
                colorKey = draft.colorKey,
                deadline = resolvedDeadline,
            )
        } else {
            Project(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                colorKey = draft.colorKey,
                deadline = resolvedDeadline,
                isCleared = false,
                tasks = emptyList(),
            )
        }

        viewModelScope.launch {
            projectRepository.upsertProject(session.user.uid, projectToSave)
            if (existingProject != null && existingProject.colorKey != draft.colorKey) {
                taskSyncDelegate.syncProjectColorToToday(
                    uid = session.user.uid,
                    project = existingProject,
                    newColorKey = draft.colorKey,
                    currentTodayTasks = session.todayTasks,
                )
            }
            feedbackController.performSuccess()
            controlState.update { it.copy(projectEditorDraft = null) }
        }
    }

    fun deleteProject(projectId: String) {
        val session = latestSession ?: return
        val targetProject = session.projects.firstOrNull { it.id == projectId }

        viewModelScope.launch {
            projectRepository.deleteProject(session.user.uid, projectId)
            val removedTodayTasks = if (targetProject != null) {
                taskSyncDelegate.removeLinkedTodayTasksForProject(
                    uid = session.user.uid,
                    project = targetProject,
                    currentTodayTasks = session.todayTasks,
                )
            } else {
                emptyList()
            }

            if (removedTodayTasks.isNotEmpty()) {
                val removedIds = removedTodayTasks.map { it.id }.toSet()
                val remainingTodayTasks = session.todayTasks.filterNot { it.id in removedIds }
                reconcileProjectSideEffects(
                    session = session,
                    updatedTodayTasks = remainingTodayTasks,
                    todayTasksChanged = true,
                    baseXpToAward = 0,
                    projectClearedTitle = null,
                    customBannerTitle = null,
                    customBannerSubtitle = null,
                )
            }

            feedbackController.performLightClick()
            controlState.update { state ->
                state.copy(
                    projectEditorDraft = state.projectEditorDraft?.takeUnless { it.editingProjectId == projectId },
                )
            }
        }
    }

    // endregion

    // region T5.2 — Project Tasks (S/M/L), + Today Sync, and Idempotent +150 XP Clear Bonus

    fun updateQuickAddTitle(title: String) {
        controlState.update { state ->
            state.copy(quickAddTaskDraft = state.quickAddTaskDraft.copy(title = title))
        }
    }

    fun updateQuickAddSize(size: TaskSize) {
        controlState.update { state ->
            state.copy(quickAddTaskDraft = state.quickAddTaskDraft.copy(size = size))
        }
    }

    fun submitQuickAddTask(projectId: String) {
        val session = latestSession ?: return
        val project = session.projects.firstOrNull { it.id == projectId } ?: return
        val draft = controlState.value.quickAddTaskDraft
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) return

        val newTask = ProjectTask(
            id = UUID.randomUUID().toString(),
            title = trimmedTitle,
            size = draft.size,
            isCompleted = false,
            linkedTodayTaskId = null,
        )

        viewModelScope.launch {
            projectRepository.upsertProject(
                session.user.uid,
                project.copy(tasks = project.tasks + newTask),
            )
            feedbackController.performLightClick()
            controlState.update { state ->
                state.copy(
                    quickAddTaskDraft = state.quickAddTaskDraft.copy(title = ""),
                )
            }
        }
    }

    fun toggleProjectTaskCompletion(
        projectId: String,
        taskId: String,
    ) {
        val session = latestSession ?: return
        val project = session.projects.firstOrNull { it.id == projectId } ?: return
        val targetTask = project.tasks.firstOrNull { it.id == taskId } ?: return
        val nextCompleted = !targetTask.isCompleted

        val updatedTask = targetTask.copy(isCompleted = nextCompleted)
        val updatedTasks = project.tasks.map { existing ->
            if (existing.id == taskId) updatedTask else existing
        }

        val allTasksCompleted = updatedTasks.isNotEmpty() && updatedTasks.all { it.isCompleted }
        val newlyCleared = allTasksCompleted && !project.isCleared
        val updatedProject = project.copy(
            tasks = updatedTasks,
            isCleared = project.isCleared || allTasksCompleted,
        )

        viewModelScope.launch {
            projectRepository.upsertProject(session.user.uid, updatedProject)

            val syncedTodayTask = taskSyncDelegate.syncProjectTaskCompletionToToday(
                uid = session.user.uid,
                projectId = projectId,
                task = updatedTask,
                completed = nextCompleted,
                currentTodayTasks = session.todayTasks,
            )
            val updatedTodayTasks = if (syncedTodayTask != null) {
                session.todayTasks.map { existing ->
                    if (existing.id == syncedTodayTask.id) syncedTodayTask else existing
                }
            } else {
                session.todayTasks
            }

            if (nextCompleted) {
                feedbackController.performSuccess()
            } else {
                feedbackController.performLightClick()
            }

            var baseXp = 0
            val canonicalTaskKey = if (nextCompleted) {
                TodayTaskSyncDelegate.projectTaskXpKey(projectId, taskId)
            } else {
                null
            }
            if (nextCompleted && canonicalTaskKey != null) {
                if (taskSyncDelegate.claimTaskXpIfFirst(canonicalTaskKey)) {
                    baseXp += xpRankEngine.taskBaseXp(targetTask.size)
                }
                if (newlyCleared) {
                    baseXp += xpRankEngine.projectClearBaseXp()
                }
            }

            reconcileProjectSideEffects(
                session = session,
                updatedTodayTasks = updatedTodayTasks,
                todayTasksChanged = syncedTodayTask != null,
                baseXpToAward = baseXp,
                completedTaskKey = canonicalTaskKey,
                projectClearedTitle = if (newlyCleared) project.title else null,
                customBannerTitle = null,
                customBannerSubtitle = null,
            )
        }
    }

    fun togglePinTaskToToday(
        projectId: String,
        taskId: String,
    ) {
        val session = latestSession ?: return
        val project = session.projects.firstOrNull { it.id == projectId } ?: return
        val targetTask = project.tasks.firstOrNull { it.id == taskId } ?: return
        val currentlyPinned = taskSyncDelegate.findLinkedTodayTask(
            projectId = projectId,
            task = targetTask,
            todayTasks = session.todayTasks,
        ) != null

        viewModelScope.launch {
            if (currentlyPinned) {
                val removed = taskSyncDelegate.unpinProjectTaskFromToday(
                    uid = session.user.uid,
                    project = project,
                    task = targetTask,
                    currentTodayTasks = session.todayTasks,
                )
                feedbackController.performLightClick()
                val remainingTodayTasks = if (removed != null) {
                    session.todayTasks.filterNot { it.id == removed.id }
                } else {
                    session.todayTasks
                }
                reconcileProjectSideEffects(
                    session = session,
                    updatedTodayTasks = remainingTodayTasks,
                    todayTasksChanged = removed != null,
                    baseXpToAward = 0,
                    projectClearedTitle = null,
                    customBannerTitle = null,
                    customBannerSubtitle = null,
                )
            } else {
                val created = taskSyncDelegate.pinProjectTaskToToday(
                    uid = session.user.uid,
                    project = project,
                    task = targetTask,
                    today = clockProvider.today(),
                    currentTodayTasks = session.todayTasks,
                ) ?: return@launch
                feedbackController.performLightClick()
                reconcileProjectSideEffects(
                    session = session,
                    updatedTodayTasks = session.todayTasks + created,
                    todayTasksChanged = true,
                    baseXpToAward = 0,
                    projectClearedTitle = null,
                    customBannerTitle = "Pinned to Today",
                    customBannerSubtitle = targetTask.title,
                )
            }
        }
    }

    fun deleteProjectTask(
        projectId: String,
        taskId: String,
    ) {
        val session = latestSession ?: return
        val project = session.projects.firstOrNull { it.id == projectId } ?: return
        val targetTask = project.tasks.firstOrNull { it.id == taskId } ?: return

        val remainingTasks = project.tasks.filterNot { it.id == taskId }
        val updatedProject = project.copy(tasks = remainingTasks)

        viewModelScope.launch {
            projectRepository.upsertProject(session.user.uid, updatedProject)
            val removedTodayTask = taskSyncDelegate.removeLinkedTodayTaskForProjectTask(
                uid = session.user.uid,
                projectId = projectId,
                task = targetTask,
                currentTodayTasks = session.todayTasks,
            )
            feedbackController.performLightClick()

            if (removedTodayTask != null) {
                val updatedTodayTasks = session.todayTasks.filterNot { it.id == removedTodayTask.id }
                reconcileProjectSideEffects(
                    session = session,
                    updatedTodayTasks = updatedTodayTasks,
                    todayTasksChanged = true,
                    baseXpToAward = 0,
                    projectClearedTitle = null,
                    customBannerTitle = null,
                    customBannerSubtitle = null,
                )
            }
        }
    }

    // endregion

    private suspend fun reconcileProjectSideEffects(
        session: ProjectsSessionData,
        updatedTodayTasks: List<TodayTask>,
        todayTasksChanged: Boolean,
        baseXpToAward: Int,
        projectClearedTitle: String?,
        customBannerTitle: String?,
        customBannerSubtitle: String?,
        completedTaskKey: String? = null,
    ) {
        val uid = session.user.uid
        val today = clockProvider.today()
        val nowMs = clockProvider.nowEpochMs()
        val existingLog = session.dailyLog ?: DailyLog(date = today)

        val effectiveStreakState = if (todayTasksChanged) {
            val tasksTotal = updatedTodayTasks.size
            val tasksCompleted = updatedTodayTasks.count { it.isCompleted }
            val evaluated = streakEngine.evaluateDailyState(
                tasksTotal = tasksTotal,
                tasksCompleted = tasksCompleted,
                studyMinutesLogged = existingLog.studyMinutesLogged,
            )
            val resolved = maxStreakTier(existingLog.streakState, evaluated)
            val updatedLog = existingLog.copy(
                tasksTotal = tasksTotal,
                tasksCompleted = tasksCompleted,
                streakState = resolved,
                blazeBonusAwarded = existingLog.blazeBonusAwarded || resolved == StreakState.BLAZE,
            )
            dailyLogRepository.upsertDailyLog(uid, updatedLog)
            resolved
        } else {
            val evaluated = streakEngine.evaluateDailyState(
                tasksTotal = updatedTodayTasks.size,
                tasksCompleted = updatedTodayTasks.count { it.isCompleted },
                studyMinutesLogged = existingLog.studyMinutesLogged,
            )
            maxStreakTier(existingLog.streakState, evaluated)
        }

        val initialProfile = session.profile ?: UserProfile(
            uid = uid,
            displayName = session.user.displayName,
            photoUrl = session.user.photoUrl,
        )
        var workingProfile = initialProfile
        var profileChanged = false
        var bannerTitle = customBannerTitle
        var bannerSubtitle = customBannerSubtitle
        var isClearBanner = false
        var primaryXpAdded = 0L

        val newlyQualifiedSpark = todayTasksChanged &&
            existingLog.streakState == StreakState.NONE &&
            (effectiveStreakState == StreakState.SPARK || effectiveStreakState == StreakState.BLAZE)
        val newlyQualifiedBlaze = todayTasksChanged &&
            existingLog.streakState != StreakState.BLAZE &&
            effectiveStreakState == StreakState.BLAZE

        if (newlyQualifiedSpark) {
            val qualified = streakEngine.recordQualifiedDay(workingProfile, effectiveStreakState)
            workingProfile = qualified.updatedProfile
            profileChanged = true
        } else if (todayTasksChanged &&
            existingLog.streakState == StreakState.SPARK &&
            effectiveStreakState == StreakState.BLAZE
        ) {
            val upgradedBlazeDays = workingProfile.consecutiveBlazeDays + 1
            val earnedBlazeFreezes = if (upgradedBlazeDays >= StreakEngine.FREEZE_REWARD_INTERVAL_DAYS) {
                StreakEngine.BLAZE_7_DAY_FREEZE_REWARD
            } else {
                0
            }
            val nextFreezes = (workingProfile.mainFreezes + earnedBlazeFreezes)
                .coerceAtMost(StreakEngine.MAX_MAIN_FREEZES)
            workingProfile = workingProfile.copy(
                mainFreezes = nextFreezes,
                consecutiveBlazeDays = if (earnedBlazeFreezes > 0) 0 else upgradedBlazeDays,
            )
            profileChanged = true
        }

        if (baseXpToAward > 0) {
            val xpCalc = xpRankEngine.calculateXp(
                baseXp = baseXpToAward,
                profile = workingProfile,
                isBlazeActive = effectiveStreakState == StreakState.BLAZE,
                nowEpochMs = nowMs,
            )
            val xpAward = xpRankEngine.applyXp(workingProfile, xpCalc.totalXp.toLong())
            workingProfile = xpAward.updatedProfile
            primaryXpAdded = xpAward.xpAdded
            profileChanged = true

            when {
                projectClearedTitle != null && xpAward.rankUpEvent != null -> {
                    bannerTitle = "Project Cleared & Rank Up!"
                    bannerSubtitle = "$projectClearedTitle · +${XpRankEngine.PROJECT_CLEAR_XP} XP Clear Bonus · Rank ${xpAward.rankUpEvent.newRank} (${xpAward.rankUpEvent.newTitle})"
                    isClearBanner = true
                }
                projectClearedTitle != null -> {
                    bannerTitle = "Project Cleared! +${XpRankEngine.PROJECT_CLEAR_XP} XP"
                    bannerSubtitle = "$projectClearedTitle · +${xpAward.xpAdded} total XP earned"
                    isClearBanner = true
                }
                xpAward.rankUpEvent != null -> {
                    bannerTitle = "Rank Up: ${xpAward.rankUpEvent.newTitle}!"
                    bannerSubtitle = "Reached Rank ${xpAward.rankUpEvent.newRank} · +${xpAward.xpAdded} XP"
                }
            }
        }

        if (profileChanged) {
            userProfileRepository.upsertProfile(uid, workingProfile)
        }

        if (todayTasksChanged) {
            widgetStateUpdater.updateLiveState(
                currentStreak = workingProfile.currentStreak,
                streakState = effectiveStreakState,
            )
        }

        if (completedTaskKey != null || projectClearedTitle != null || newlyQualifiedSpark || newlyQualifiedBlaze || primaryXpAdded > 0L) {
            gamificationTracker.recordProgress(
                GamificationAction(
                    uid = uid,
                    today = today,
                    nowEpochMs = nowMs,
                    profileBeforeAction = initialProfile,
                    profileAfterPrimaryAction = workingProfile,
                    isBlazeActive = effectiveStreakState == StreakState.BLAZE,
                    primaryXpAdded = primaryXpAdded,
                    completedTaskKey = completedTaskKey,
                    isTodayTaskCompletion = false,
                    projectClearedTitle = projectClearedTitle,
                    sparkQualifiedToday = newlyQualifiedSpark,
                    blazeQualifiedToday = newlyQualifiedBlaze,
                ),
            )
        }

        if (bannerTitle != null && bannerSubtitle != null) {
            showBanner(
                title = bannerTitle,
                subtitle = bannerSubtitle,
                isClearBonus = isClearBanner,
            )
        }
    }

    private fun showBanner(
        title: String,
        subtitle: String,
        isClearBonus: Boolean,
    ) {
        val nextId = bannerIdCounter.getAndIncrement()
        controlState.update {
            it.copy(
                bannerMessage = ProjectBannerMessage(
                    id = nextId,
                    title = title,
                    subtitle = subtitle,
                    isClearBonus = isClearBonus,
                ),
            )
        }
    }

    private fun maxStreakTier(a: StreakState, b: StreakState): StreakState {
        fun rank(state: StreakState): Int = when (state) {
            StreakState.NONE -> 0
            StreakState.FROZEN -> 1
            StreakState.SPARK -> 2
            StreakState.BLAZE -> 3
        }
        return if (rank(a) >= rank(b)) a else b
    }

    companion object {
        const val MIN_DEADLINE_OFFSET_DAYS = -365
        const val MAX_DEADLINE_OFFSET_DAYS = 365
        const val DEFAULT_DEADLINE_OFFSET_DAYS = 7
    }
}
