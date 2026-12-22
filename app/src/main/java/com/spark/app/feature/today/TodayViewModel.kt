package com.spark.app.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.GamificationAction
import com.spark.app.domain.engine.GamificationProgressTracker
import com.spark.app.domain.engine.RoutineEngine
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskPriority
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.toTaskSize
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.RoutineRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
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
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * MVI ViewModel for the Today Command Center (T3.1, T3.2, T3.3).
 * Coordinates Daily Routines, Unified Today To-Do List, live Spark/Blaze streak evaluation,
 * XP/Rank updates, bidirectional Study/Project task sync, and cross-feature gamification tracking.
 */
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val userProfileRepository: UserProfileRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val todayTaskRepository: TodayTaskRepository,
    private val routineRepository: RoutineRepository,
    private val clockProvider: ClockProvider,
    private val streakEngine: StreakEngine,
    private val routineEngine: RoutineEngine,
    private val xpRankEngine: XpRankEngine,
    private val taskSyncDelegate: TodayTaskSyncDelegate,
    private val feedbackController: FeedbackController,
    private val gamificationTracker: GamificationProgressTracker,
    private val widgetStateUpdater: WidgetStateUpdater,
) : ViewModel() {

    private data class ModalState(
        val showRoutineManagerSheet: Boolean = false,
        val routineEditor: RoutineEditorState? = null,
        val showQuickAddTaskSheet: Boolean = false,
        val quickAddTask: QuickAddTaskState = QuickAddTaskState(),
        val bannerMessage: TodayBannerMessage? = null,
    )

    private data class LiveSessionData(
        val user: AuthUser,
        val profile: UserProfile?,
        val dailyLog: DailyLog?,
        val routines: List<Routine>,
        val todayTasks: List<TodayTask>,
    )

    private val modalState = MutableStateFlow(ModalState())
    private val bannerIdCounter = AtomicLong(1L)

    private var latestSession: LiveSessionData? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val liveSessionFlow = authManager.currentUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf<LiveSessionData?>(null)
        } else {
            val today = clockProvider.today()
            combine(
                userProfileRepository.observeProfile(user.uid).catch { emit(null) },
                dailyLogRepository.observeDailyLog(user.uid, today).catch { emit(null) },
                routineRepository.observeRoutines(user.uid).catch { emit(emptyList()) },
                todayTaskRepository.observeTodayTasks(user.uid, today).catch { emit(emptyList()) },
            ) { profile, dailyLog, routines, tasks ->
                LiveSessionData(
                    user = user,
                    profile = profile,
                    dailyLog = dailyLog,
                    routines = routines,
                    todayTasks = tasks,
                )
            }
        }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        liveSessionFlow,
        modalState,
    ) { session, modal ->
        latestSession = session
        if (session == null) {
            TodayUiState(
                isLoading = true,
                todayDateLabel = formatTodayDateLabel(clockProvider.today()),
                showRoutineManagerSheet = modal.showRoutineManagerSheet,
                routineEditor = modal.routineEditor,
                showQuickAddTaskSheet = modal.showQuickAddTaskSheet,
                quickAddTask = modal.quickAddTask,
                bannerMessage = modal.bannerMessage,
            )
        } else {
            buildUiState(
                session = session,
                modal = modal,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState(
            isLoading = true,
            todayDateLabel = formatTodayDateLabel(clockProvider.today()),
        ),
    )

    private fun buildUiState(
        session: LiveSessionData,
        modal: ModalState,
    ): TodayUiState {
        val profile = session.profile ?: UserProfile(
            uid = session.user.uid,
            displayName = session.user.displayName,
            photoUrl = session.user.photoUrl,
        )
        val sortedTasks = session.todayTasks.sortedWith(
            compareBy<TodayTask> { it.priority.ordinal }
                .thenBy { it.isCompleted }
                .thenBy { it.scheduledTime == null }
                .thenBy { it.scheduledTime.orEmpty() }
                .thenBy { it.title.lowercase() },
        )
        val tasksTotal = sortedTasks.size
        val tasksCompleted = sortedTasks.count { it.isCompleted }
        val studyMinutes = session.dailyLog?.studyMinutesLogged ?: 0

        val progressSnapshot = streakEngine.evaluateProgress(
            tasksTotal = tasksTotal,
            tasksCompleted = tasksCompleted,
            studyMinutesLogged = studyMinutes,
        )
        val settledState = session.dailyLog?.streakState ?: StreakState.NONE
        val effectiveStreakState = maxStreakTier(settledState, progressSnapshot.state)

        val hero = buildHeroFlameUiState(
            snapshot = progressSnapshot,
            effectiveStreakState = effectiveStreakState,
            tasksCompleted = tasksCompleted,
            tasksTotal = tasksTotal,
            studyMinutesLogged = studyMinutes,
            localHour = clockProvider.currentHour(),
            currentStreak = profile.currentStreak,
        )

        val routineGroups = listOf(
            RoutineSlot.MORNING to "MORNING",
            RoutineSlot.DAY to "DAY",
            RoutineSlot.NIGHT to "NIGHT",
        ).mapNotNull { (slot, label) ->
            val items = session.routines
                .filter { it.slot == slot }
                .sortedWith(compareBy<Routine> { it.isCompletedToday }.thenBy { it.title.lowercase() })
            if (items.isEmpty()) null else RoutineSlotGroup(slot = slot, label = label, routines = items)
        }

        val sortedAllRoutines = session.routines.sortedWith(
            compareBy<Routine> { it.slot.ordinal }.thenBy { it.title.lowercase() },
        )

        val rankInfo = xpRankEngine.getRankInfo(profile.xp)
        val isBoosterActive = xpRankEngine.isXpBoosterActive(profile, clockProvider.nowEpochMs())

        return TodayUiState(
            isLoading = false,
            todayDateLabel = formatTodayDateLabel(clockProvider.today()),
            displayName = profile.displayName.ifBlank { session.user.displayName.ifBlank { "Spark User" } },
            email = session.user.email,
            totalXp = profile.xp,
            currentStreak = profile.currentStreak,
            mainFreezes = profile.mainFreezes,
            routineFreezes = profile.routineFreezes,
            isXpBoosterActive = isBoosterActive,
            rankInfo = rankInfo,
            hero = hero,
            routineGroups = routineGroups,
            allRoutines = sortedAllRoutines,
            todayTasks = sortedTasks,
            showRoutineManagerSheet = modal.showRoutineManagerSheet,
            routineEditor = modal.routineEditor,
            showQuickAddTaskSheet = modal.showQuickAddTaskSheet,
            quickAddTask = modal.quickAddTask,
            bannerMessage = modal.bannerMessage,
        )
    }

    // endregion

    // region Daily Routines Manager & Interactions (T3.1 & T3.2)

    fun openRoutineManager() {
        modalState.update { it.copy(showRoutineManagerSheet = true, routineEditor = null) }
    }

    fun dismissRoutineManager() {
        modalState.update { it.copy(showRoutineManagerSheet = false, routineEditor = null) }
    }

    fun startNewRoutine() {
        modalState.update {
            it.copy(
                showRoutineManagerSheet = true,
                routineEditor = RoutineEditorState(),
            )
        }
    }

    fun startEditRoutine(routine: Routine) {
        modalState.update {
            it.copy(
                showRoutineManagerSheet = true,
                routineEditor = RoutineEditorState(
                    editingRoutineId = routine.id,
                    title = routine.title,
                    slot = routine.slot,
                    mode = routine.mode,
                    targetCount = routine.targetCount.coerceAtLeast(2),
                    existingRoutine = routine,
                ),
            )
        }
    }

    fun cancelRoutineEditor() {
        modalState.update { it.copy(routineEditor = null) }
    }

    fun updateRoutineEditorTitle(title: String) {
        modalState.update { state ->
            state.copy(routineEditor = state.routineEditor?.copy(title = title))
        }
    }

    fun updateRoutineEditorSlot(slot: RoutineSlot) {
        modalState.update { state ->
            state.copy(routineEditor = state.routineEditor?.copy(slot = slot))
        }
    }

    fun updateRoutineEditorMode(mode: RoutineMode) {
        modalState.update { state ->
            state.copy(routineEditor = state.routineEditor?.copy(mode = mode))
        }
    }

    fun updateRoutineEditorTargetCount(count: Int) {
        val clamped = count.coerceIn(MIN_COUNTER_TARGET, MAX_COUNTER_TARGET)
        modalState.update { state ->
            state.copy(routineEditor = state.routineEditor?.copy(targetCount = clamped))
        }
    }

    fun saveRoutine() {
        val session = latestSession ?: return
        val editor = modalState.value.routineEditor ?: return
        val trimmedTitle = editor.title.trim()
        if (trimmedTitle.isEmpty()) return

        val resolvedTarget = when (editor.mode) {
            RoutineMode.CHECK -> 1
            RoutineMode.COUNTER -> editor.targetCount.coerceIn(MIN_COUNTER_TARGET, MAX_COUNTER_TARGET)
        }

        val existing = editor.existingRoutine
        val routineToSave = if (existing != null) {
            val clampedCurrent = existing.currentCount.coerceAtMost(resolvedTarget)
            existing.copy(
                title = trimmedTitle,
                slot = editor.slot,
                mode = editor.mode,
                targetCount = resolvedTarget,
                currentCount = clampedCurrent,
                isCompletedToday = existing.isCompletedToday && clampedCurrent >= resolvedTarget,
            )
        } else {
            Routine(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                slot = editor.slot,
                mode = editor.mode,
                targetCount = resolvedTarget,
            )
        }

        viewModelScope.launch {
            routineRepository.upsertRoutine(session.user.uid, routineToSave)
            modalState.update { it.copy(routineEditor = null) }
        }
    }

    fun deleteRoutine(routineId: String) {
        val session = latestSession ?: return
        viewModelScope.launch {
            routineRepository.deleteRoutine(session.user.uid, routineId)
            modalState.update { state ->
                val clearingEditor = state.routineEditor?.editingRoutineId == routineId
                if (clearingEditor) state.copy(routineEditor = null) else state
            }
        }
    }

    /**
     * Handles tap-to-check (`CHECK`) or tap-to-increment (`COUNTER`) on a daily routine row.
     * Wired through [RoutineEngine.recordCompletion]: strictly 0 direct XP on daily check-offs,
     * awarding XP only upon crossing 14 / 30 / 60 day consistency milestones.
     */
    fun onRoutineTap(routine: Routine) {
        val session = latestSession ?: return
        if (routine.isCompletedToday) return

        val today = clockProvider.today()
        val result = routineEngine.recordCompletion(routine = routine, today = today)

        viewModelScope.launch {
            routineRepository.upsertRoutine(session.user.uid, result.updatedRoutine)

            if (result.newlyCompletedToday) {
                feedbackController.performSuccess()
            } else {
                feedbackController.performLightClick()
            }

            val updatedRoutines = session.routines.map { existing ->
                if (existing.id == routine.id) result.updatedRoutine else existing
            }
            val allRoutinesDoneToday = result.newlyCompletedToday &&
                updatedRoutines.isNotEmpty() &&
                updatedRoutines.all { it.isCompletedToday }

            val baseProfile = session.profile ?: UserProfile(
                uid = session.user.uid,
                displayName = session.user.displayName,
                photoUrl = session.user.photoUrl,
            )
            val isBlazeActive = isBlazeActiveForSession(session)
            val nowMs = clockProvider.nowEpochMs()
            var workingProfile = baseProfile
            var milestoneXpAdded = 0L

            val milestone = result.milestoneEvent
            if (milestone != null && result.milestoneXpAwarded > 0) {
                val xpCalc = xpRankEngine.calculateXp(
                    baseXp = result.milestoneXpAwarded,
                    profile = baseProfile,
                    isBlazeActive = isBlazeActive,
                    nowEpochMs = nowMs,
                )
                val award = xpRankEngine.applyXp(baseProfile, xpCalc.totalXp.toLong())
                workingProfile = award.updatedProfile
                milestoneXpAdded = award.xpAdded
                userProfileRepository.upsertProfile(session.user.uid, workingProfile)

                showBanner(
                    title = "${milestone.milestoneDays}-Day Routine Milestone!",
                    subtitle = "${milestone.routineTitle} • +${award.xpAdded} XP",
                    isXpAccent = true,
                )
            }

            if (allRoutinesDoneToday || milestoneXpAdded > 0L) {
                gamificationTracker.recordProgress(
                    GamificationAction(
                        uid = session.user.uid,
                        today = today,
                        nowEpochMs = nowMs,
                        profileBeforeAction = baseProfile,
                        profileAfterPrimaryAction = workingProfile,
                        isBlazeActive = isBlazeActive,
                        primaryXpAdded = milestoneXpAdded,
                        allRoutinesCompletedToday = allRoutinesDoneToday,
                    ),
                )
            }
        }
    }

    // endregion

    // region Unified Today To-Do List (T3.3)

    fun openQuickAddTask() {
        modalState.update {
            it.copy(
                showQuickAddTaskSheet = true,
                quickAddTask = QuickAddTaskState(),
            )
        }
    }

    fun dismissQuickAddTask() {
        modalState.update { it.copy(showQuickAddTaskSheet = false) }
    }

    fun updateQuickAddTitle(title: String) {
        modalState.update { it.copy(quickAddTask = it.quickAddTask.copy(title = title)) }
    }

    fun updateQuickAddPriority(priority: TaskPriority) {
        modalState.update { it.copy(quickAddTask = it.quickAddTask.copy(priority = priority)) }
    }

    fun updateQuickAddScheduleDay(scheduleDay: TaskScheduleDay) {
        modalState.update { it.copy(quickAddTask = it.quickAddTask.copy(scheduleDay = scheduleDay)) }
    }

    fun updateQuickAddHasTime(hasTime: Boolean) {
        modalState.update { it.copy(quickAddTask = it.quickAddTask.copy(hasScheduledTime = hasTime)) }
    }

    fun updateQuickAddTime(hour: Int, minute: Int) {
        modalState.update {
            it.copy(
                quickAddTask = it.quickAddTask.copy(
                    scheduledHour = hour.coerceIn(0, 23),
                    scheduledMinute = minute.coerceIn(0, 59),
                ),
            )
        }
    }

    fun submitQuickAddTask() {
        val session = latestSession ?: return
        val draft = modalState.value.quickAddTask
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) return

        val today = clockProvider.today()
        val targetDate = today.plusDays(draft.scheduleDay.offsetDays)
        val scheduledTime = draft.formattedScheduledTime
        val newTask = TodayTask(
            id = UUID.randomUUID().toString(),
            title = trimmedTitle,
            size = draft.priority.toTaskSize(),
            isCompleted = false,
            sourceType = TaskSourceType.MANUAL,
            createdDate = targetDate,
            scheduledTime = scheduledTime,
        )

        viewModelScope.launch {
            todayTaskRepository.upsertTask(session.user.uid, newTask)
            if (draft.scheduleDay == TaskScheduleDay.TODAY) {
                val updatedTasks = session.todayTasks + newTask
                reconcileDailyLogAndStreak(
                    session = session,
                    updatedTasks = updatedTasks,
                    xpBaseToAward = 0,
                    awardedTaskId = null,
                )
            } else {
                val subtitle = if (scheduledTime != null) "$trimmedTitle · $scheduledTime" else trimmedTitle
                showBanner(
                    title = "Scheduled for ${draft.scheduleDay.label}",
                    subtitle = subtitle,
                    isXpAccent = false,
                )
            }
            modalState.update {
                it.copy(
                    showQuickAddTaskSheet = false,
                    quickAddTask = QuickAddTaskState(),
                )
            }
        }
    }

    fun toggleTaskCompletion(task: TodayTask) {
        val session = latestSession ?: return
        val nextCompleted = !task.isCompleted
        val updatedTask = task.copy(isCompleted = nextCompleted)

        viewModelScope.launch {
            todayTaskRepository.upsertTask(session.user.uid, updatedTask)

            val syncResult = taskSyncDelegate.syncCompletion(
                uid = session.user.uid,
                task = updatedTask,
                completed = nextCompleted,
            )

            var baseXp = 0
            val canonicalKey = if (nextCompleted) {
                taskSyncDelegate.canonicalXpKeyForTodayTask(task)
            } else {
                null
            }
            val completedExamStageKey = if (nextCompleted && task.sourceType == TaskSourceType.EXAM_STAGE) {
                canonicalKey
            } else {
                null
            }
            if (nextCompleted && canonicalKey != null) {
                if (taskSyncDelegate.claimTaskXpIfFirst(canonicalKey)) {
                    baseXp += when (task.sourceType) {
                        TaskSourceType.EXAM_STAGE -> task.examStage?.let { xpRankEngine.examStageBaseXp(it) }
                            ?: xpRankEngine.taskBaseXp(task.size)
                        else -> xpRankEngine.taskBaseXp(task.size)
                    }
                }
                if (syncResult.projectClearedTitle != null) {
                    baseXp += xpRankEngine.projectClearBaseXp()
                }
            }

            if (nextCompleted) {
                feedbackController.performSuccess()
            } else {
                feedbackController.performLightClick()
            }

            val updatedTasks = session.todayTasks.map { existing ->
                if (existing.id == task.id) updatedTask else existing
            }
            reconcileDailyLogAndStreak(
                session = session,
                updatedTasks = updatedTasks,
                xpBaseToAward = baseXp,
                awardedTaskId = if (nextCompleted) task.id else null,
                completedTaskKey = canonicalKey,
                completedExamStageKey = completedExamStageKey,
                projectClearedTitle = syncResult.projectClearedTitle,
            )
        }
    }

    fun deleteOrUnpinTask(task: TodayTask) {
        val session = latestSession ?: return
        viewModelScope.launch {
            todayTaskRepository.deleteTask(session.user.uid, task.id)
            taskSyncDelegate.unpinSourceLink(session.user.uid, task)

            val updatedTasks = session.todayTasks.filterNot { it.id == task.id }
            reconcileDailyLogAndStreak(
                session = session,
                updatedTasks = updatedTasks,
                xpBaseToAward = 0,
                awardedTaskId = null,
            )
        }
    }

    fun dismissBanner() {
        modalState.update { it.copy(bannerMessage = null) }
    }

    // endregion

    private suspend fun reconcileDailyLogAndStreak(
        session: LiveSessionData,
        updatedTasks: List<TodayTask>,
        xpBaseToAward: Int,
        awardedTaskId: String?,
        completedTaskKey: String? = null,
        completedExamStageKey: String? = null,
        projectClearedTitle: String? = null,
    ) {
        val uid = session.user.uid
        val today = clockProvider.today()
        val nowMs = clockProvider.nowEpochMs()
        val existingLog = session.dailyLog ?: DailyLog(date = today)
        val tasksTotal = updatedTasks.size
        val tasksCompleted = updatedTasks.count { it.isCompleted }
        val studyMinutes = existingLog.studyMinutesLogged

        val evaluatedState = streakEngine.evaluateDailyState(
            tasksTotal = tasksTotal,
            tasksCompleted = tasksCompleted,
            studyMinutesLogged = studyMinutes,
        )
        val previousState = existingLog.streakState
        val effectiveState = maxStreakTier(previousState, evaluatedState)

        val updatedLog = existingLog.copy(
            tasksTotal = tasksTotal,
            tasksCompleted = tasksCompleted,
            streakState = effectiveState,
            blazeBonusAwarded = existingLog.blazeBonusAwarded || effectiveState == StreakState.BLAZE,
        )
        dailyLogRepository.upsertDailyLog(uid, updatedLog)

        val initialProfile = session.profile ?: UserProfile(
            uid = uid,
            displayName = session.user.displayName,
            photoUrl = session.user.photoUrl,
        )
        var workingProfile = initialProfile
        var profileChanged = false
        var bannerTitle: String? = null
        var bannerSubtitle: String? = null
        var primaryXpAdded = 0L

        val newlyQualifiedSpark = previousState == StreakState.NONE &&
            (effectiveState == StreakState.SPARK || effectiveState == StreakState.BLAZE)
        val newlyQualifiedBlaze = previousState != StreakState.BLAZE &&
            effectiveState == StreakState.BLAZE

        // Credit newly qualified Spark/Blaze day or upgrade Spark -> Blaze without double-incrementing streak.
        if (newlyQualifiedSpark) {
            val qualified = streakEngine.recordQualifiedDay(workingProfile, effectiveState)
            workingProfile = qualified.updatedProfile
            profileChanged = true
            bannerTitle = if (effectiveState == StreakState.BLAZE) "Blaze Unlocked!" else "Spark Secured!"
            bannerSubtitle = "Streak is now ${workingProfile.currentStreak} days"
        } else if (previousState == StreakState.SPARK && effectiveState == StreakState.BLAZE) {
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
            bannerTitle = "Upgraded to Blaze!"
            bannerSubtitle = "+50% Bonus Daily XP is now active"
        }

        if (xpBaseToAward > 0 && awardedTaskId != null) {
            val xpCalc = xpRankEngine.calculateXp(
                baseXp = xpBaseToAward,
                profile = workingProfile,
                isBlazeActive = effectiveState == StreakState.BLAZE,
                nowEpochMs = nowMs,
            )
            val xpAward = xpRankEngine.applyXp(workingProfile, xpCalc.totalXp.toLong())
            workingProfile = xpAward.updatedProfile
            primaryXpAdded = xpAward.xpAdded
            profileChanged = true

            when {
                xpAward.rankUpEvent != null -> {
                    bannerTitle = "Rank Up: ${xpAward.rankUpEvent.newTitle}!"
                    bannerSubtitle = "Reached Rank ${xpAward.rankUpEvent.newRank} • +${xpAward.xpAdded} XP"
                }
                projectClearedTitle != null -> {
                    bannerTitle = "Project Cleared: $projectClearedTitle"
                    bannerSubtitle = "+${xpAward.xpAdded} XP earned"
                }
            }
        }

        if (profileChanged) {
            userProfileRepository.upsertProfile(uid, workingProfile)
        }

        widgetStateUpdater.updateLiveState(
            currentStreak = workingProfile.currentStreak,
            streakState = effectiveState,
        )

        if (completedTaskKey != null || completedExamStageKey != null || projectClearedTitle != null ||
            newlyQualifiedSpark || newlyQualifiedBlaze || primaryXpAdded > 0L
        ) {
            gamificationTracker.recordProgress(
                GamificationAction(
                    uid = uid,
                    today = today,
                    nowEpochMs = nowMs,
                    profileBeforeAction = initialProfile,
                    profileAfterPrimaryAction = workingProfile,
                    isBlazeActive = effectiveState == StreakState.BLAZE,
                    primaryXpAdded = primaryXpAdded,
                    completedTaskKey = completedTaskKey,
                    isTodayTaskCompletion = completedTaskKey != null,
                    completedExamStageKey = completedExamStageKey,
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
                isXpAccent = true,
            )
        }
    }

    private fun isBlazeActiveForSession(session: LiveSessionData): Boolean {
        val existingState = session.dailyLog?.streakState ?: StreakState.NONE
        if (existingState == StreakState.BLAZE) return true
        val evaluated = streakEngine.evaluateDailyState(
            tasksTotal = session.todayTasks.size,
            tasksCompleted = session.todayTasks.count { it.isCompleted },
            studyMinutesLogged = session.dailyLog?.studyMinutesLogged ?: 0,
        )
        return evaluated == StreakState.BLAZE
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

    private fun showBanner(
        title: String,
        subtitle: String,
        isXpAccent: Boolean,
    ) {
        val nextId = bannerIdCounter.getAndIncrement()
        modalState.update {
            it.copy(
                bannerMessage = TodayBannerMessage(
                    id = nextId,
                    title = title,
                    subtitle = subtitle,
                    isXpAccent = isXpAccent,
                ),
            )
        }
    }

    companion object {
        const val MIN_COUNTER_TARGET = 2
        const val MAX_COUNTER_TARGET = 20
    }
}
