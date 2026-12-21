package com.spark.app.feature.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.GamificationAction
import com.spark.app.domain.engine.GamificationProgressTracker
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.StudySessionTag
import com.spark.app.domain.model.StudyTimerMode
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.widget.WidgetStateUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * MVI ViewModel for the full-screen Study Focus Timer (Task T4.5).
 *
 * Uses timestamp-based elapsed math via [ClockProvider.nowEpochMs] so locking the phone screen
 * never drifts or pauses the timer. Tracks Deep Focus (+25% XP) via `ON_STOP` paired with
 * `PowerManager.isInteractive`, and syncs completed sessions to [StudyRepository],
 * [DailyLogRepository], [StreakEngine], [XpRankEngine], and [GamificationProgressTracker].
 */
@HiltViewModel
class FocusTimerViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val studyRepository: StudyRepository,
    private val todayTaskRepository: TodayTaskRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val userProfileRepository: UserProfileRepository,
    private val clockProvider: ClockProvider,
    private val streakEngine: StreakEngine,
    private val xpRankEngine: XpRankEngine,
    private val feedbackController: FeedbackController,
    private val gamificationTracker: GamificationProgressTracker,
    private val widgetStateUpdater: WidgetStateUpdater,
) : ViewModel() {

    private data class FocusSessionData(
        val user: AuthUser,
        val profile: UserProfile?,
        val dailyLog: DailyLog?,
        val todayTasks: List<TodayTask>,
        val books: List<Book>,
        val homework: List<Homework>,
        val exams: List<Exam>,
    )

    private data class TimerControlState(
        val phase: FocusTimerPhase = FocusTimerPhase.IDLE,
        val mode: StudyTimerMode = StudyTimerMode.POMODORO,
        val pomodoroMinutes: Int = FocusTimerUiState.DEFAULT_POMODORO_MINUTES,
        val accumulatedElapsedMs: Long = 0L,
        val runningSinceEpochMs: Long? = null,
        val displayElapsedMs: Long = 0L,
        val deepFocusEarned: Boolean = true,
        val selectedTargetId: String? = null,
        val showTargetPicker: Boolean = false,
        val showDiscardPrompt: Boolean = false,
        val postSessionDraft: PostSessionLogDraft? = null,
        val sessionSaved: Boolean = false,
    )

    private val controlState = MutableStateFlow(TimerControlState())
    private var latestSession: FocusSessionData? = null
    private var latestTargets: List<FocusStudyTarget> = listOf(FocusTimerUiState.GENERAL_STUDY_TARGET)
    private var tickerJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sessionFlow = authManager.currentUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf<FocusSessionData?>(null)
        } else {
            val today = clockProvider.today()
            val studyDataFlow = combine(
                studyRepository.observeBooks(user.uid).catch { emit(emptyList()) },
                studyRepository.observeHomework(user.uid).catch { emit(emptyList()) },
                studyRepository.observeExams(user.uid).catch { emit(emptyList()) },
            ) { books, homework, exams ->
                Triple(books, homework, exams)
            }
            val dailyDataFlow = combine(
                userProfileRepository.observeProfile(user.uid).catch { emit(null) },
                dailyLogRepository.observeDailyLog(user.uid, today).catch { emit(null) },
                todayTaskRepository.observeTodayTasks(user.uid, today).catch { emit(emptyList()) },
            ) { profile, dailyLog, todayTasks ->
                Triple(profile, dailyLog, todayTasks)
            }
            combine(studyDataFlow, dailyDataFlow) { (books, homework, exams), (profile, dailyLog, todayTasks) ->
                FocusSessionData(
                    user = user,
                    profile = profile,
                    dailyLog = dailyLog,
                    todayTasks = todayTasks,
                    books = books,
                    homework = homework,
                    exams = exams,
                )
            }
        }
    }

    val uiState: StateFlow<FocusTimerUiState> = combine(
        sessionFlow,
        controlState,
    ) { session, control ->
        latestSession = session
        val targets = if (session != null) {
            buildAvailableTargets(session)
        } else {
            listOf(FocusTimerUiState.GENERAL_STUDY_TARGET)
        }
        latestTargets = targets

        val resolvedTarget = targets.firstOrNull { it.id == control.selectedTargetId }
            ?: targets.firstOrNull()
            ?: FocusTimerUiState.GENERAL_STUDY_TARGET

        FocusTimerUiState(
            isLoading = session == null,
            phase = control.phase,
            mode = control.mode,
            pomodoroMinutes = control.pomodoroMinutes,
            elapsedMs = control.displayElapsedMs,
            deepFocusEarned = control.deepFocusEarned,
            selectedTarget = resolvedTarget,
            availableTargets = targets,
            todayStudyMinutesLogged = session?.dailyLog?.studyMinutesLogged ?: 0,
            showTargetPicker = control.showTargetPicker,
            showDiscardPrompt = control.showDiscardPrompt,
            postSessionDraft = control.postSessionDraft,
            sessionSaved = control.sessionSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FocusTimerUiState(),
    )

    // region Setup Controls (Idle)

    fun selectMode(mode: StudyTimerMode) {
        controlState.update { state ->
            if (state.phase != FocusTimerPhase.IDLE) return@update state
            state.copy(mode = mode)
        }
    }

    fun updatePomodoroMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(
            FocusTimerUiState.MIN_POMODORO_MINUTES,
            FocusTimerUiState.MAX_POMODORO_MINUTES,
        )
        controlState.update { state ->
            if (state.phase != FocusTimerPhase.IDLE) return@update state
            state.copy(pomodoroMinutes = clamped)
        }
    }

    fun openTargetPicker() {
        controlState.update { state ->
            if (state.phase != FocusTimerPhase.IDLE) return@update state
            state.copy(showTargetPicker = true)
        }
    }

    fun dismissTargetPicker() {
        controlState.update { it.copy(showTargetPicker = false) }
    }

    fun selectTarget(targetId: String) {
        controlState.update { state ->
            state.copy(
                selectedTargetId = targetId,
                showTargetPicker = false,
            )
        }
    }

    // endregion

    // region Timer Lifecycle & Deep Focus

    fun startTimer() {
        val current = controlState.value
        if (current.phase != FocusTimerPhase.IDLE) return
        val nowMs = clockProvider.nowEpochMs()
        controlState.update {
            it.copy(
                phase = FocusTimerPhase.RUNNING,
                accumulatedElapsedMs = 0L,
                runningSinceEpochMs = nowMs,
                displayElapsedMs = 0L,
                deepFocusEarned = true,
                showTargetPicker = false,
                showDiscardPrompt = false,
                postSessionDraft = null,
            )
        }
        startTicker()
    }

    fun pauseTimer() {
        val current = controlState.value
        if (current.phase != FocusTimerPhase.RUNNING) return
        val elapsed = computeElapsedMs(current, clockProvider.nowEpochMs())
        stopTicker()
        controlState.update {
            it.copy(
                phase = FocusTimerPhase.PAUSED,
                accumulatedElapsedMs = elapsed,
                runningSinceEpochMs = null,
                displayElapsedMs = elapsed,
            )
        }
    }

    fun resumeTimer() {
        val current = controlState.value
        if (current.phase != FocusTimerPhase.PAUSED) return
        val nowMs = clockProvider.nowEpochMs()
        controlState.update {
            it.copy(
                phase = FocusTimerPhase.RUNNING,
                runningSinceEpochMs = nowMs,
                showDiscardPrompt = false,
                postSessionDraft = null,
            )
        }
        startTicker()
    }

    /**
     * Recomputes elapsed time from [ClockProvider.nowEpochMs].
     * Called periodically while running and immediately on `ON_RESUME` after screen unlock.
     */
    fun syncElapsedTime() {
        val current = controlState.value
        if (current.phase != FocusTimerPhase.RUNNING) return

        val rawElapsed = computeElapsedMs(current, clockProvider.nowEpochMs())
        if (current.mode == StudyTimerMode.POMODORO) {
            val targetMs = current.pomodoroMinutes * 60_000L
            if (rawElapsed >= targetMs) {
                completePomodoro(targetMs = targetMs, deepFocusEarned = current.deepFocusEarned)
                return
            }
        }
        controlState.update { state ->
            if (state.phase != FocusTimerPhase.RUNNING) state
            else state.copy(displayElapsedMs = rawElapsed)
        }
    }

    /**
     * Evaluates Deep Focus (`+25% XP`) when the app moves to `ON_STOP`.
     *
     * - `isScreenInteractive == false`: screen was locked/turned off -> Deep Focus stays intact.
     * - `isScreenInteractive == true`: user switched away to another app while screen is awake
     *   -> forfeits ONLY the `+25%` bonus; elapsed study minutes are never deleted or penalized.
     */
    fun onAppStopped(isScreenInteractive: Boolean) {
        val current = controlState.value
        if (current.phase != FocusTimerPhase.RUNNING) return
        if (isScreenInteractive && current.deepFocusEarned) {
            controlState.update { state ->
                if (state.phase == FocusTimerPhase.RUNNING) {
                    state.copy(deepFocusEarned = false)
                } else {
                    state
                }
            }
        }
    }

    /**
     * Invoked when the user taps `Finish` (or hardware Back while a session is active).
     * Opens the post-session log sheet if at least 1 minute is logged, or a compact discard prompt
     * if under 1 minute.
     */
    fun requestFinish() {
        val current = controlState.value
        if (current.phase == FocusTimerPhase.IDLE) return

        val elapsed = computeElapsedMs(current, clockProvider.nowEpochMs())
        stopTicker()

        val clampedElapsed = if (current.mode == StudyTimerMode.POMODORO) {
            elapsed.coerceAtMost(current.pomodoroMinutes * 60_000L)
        } else {
            elapsed
        }
        val loggedMinutes = (clampedElapsed / 60_000L).toInt()

        if (loggedMinutes < 1) {
            controlState.update {
                it.copy(
                    phase = FocusTimerPhase.PAUSED,
                    accumulatedElapsedMs = clampedElapsed,
                    runningSinceEpochMs = null,
                    displayElapsedMs = clampedElapsed,
                    showDiscardPrompt = true,
                    postSessionDraft = null,
                )
            }
        } else {
            val draft = buildPostSessionDraft(
                durationMinutes = loggedMinutes,
                deepFocusEarned = current.deepFocusEarned,
                selectedTarget = resolveSelectedTarget(current.selectedTargetId),
            )
            controlState.update {
                it.copy(
                    phase = if (it.phase == FocusTimerPhase.COMPLETED) {
                        FocusTimerPhase.COMPLETED
                    } else {
                        FocusTimerPhase.PAUSED
                    },
                    accumulatedElapsedMs = clampedElapsed,
                    runningSinceEpochMs = null,
                    displayElapsedMs = clampedElapsed,
                    showDiscardPrompt = false,
                    postSessionDraft = draft,
                )
            }
        }
    }

    fun dismissDiscardPrompt() {
        controlState.update { it.copy(showDiscardPrompt = false) }
    }

    fun discardSession() {
        stopTicker()
        controlState.update {
            it.copy(
                phase = FocusTimerPhase.IDLE,
                accumulatedElapsedMs = 0L,
                runningSinceEpochMs = null,
                displayElapsedMs = 0L,
                deepFocusEarned = true,
                showDiscardPrompt = false,
                postSessionDraft = null,
            )
        }
    }

    // endregion

    // region Post-Session Log Sheet & Gamification Sync

    fun selectPostSessionTag(tag: StudySessionTag) {
        controlState.update { state ->
            val draft = state.postSessionDraft ?: return@update state
            state.copy(postSessionDraft = draft.copy(selectedTag = tag))
        }
    }

    fun updatePostSessionNote(note: String) {
        val singleLine = note.replace("\n", " ").take(MAX_NOTE_LENGTH)
        controlState.update { state ->
            val draft = state.postSessionDraft ?: return@update state
            state.copy(postSessionDraft = draft.copy(note = singleLine))
        }
    }

    fun dismissPostSessionSheet() {
        controlState.update { it.copy(postSessionDraft = null) }
    }

    fun saveSession() {
        val session = latestSession ?: return
        val control = controlState.value
        val draft = control.postSessionDraft ?: return
        if (draft.isSaving || draft.durationMinutes < 1) return

        val target = resolveSelectedTarget(control.selectedTargetId)

        controlState.update {
            it.copy(postSessionDraft = draft.copy(isSaving = true))
        }

        viewModelScope.launch {
            try {
                val uid = session.user.uid
                val today = clockProvider.today()
                val nowMs = clockProvider.nowEpochMs()

                val existingLog = session.dailyLog ?: DailyLog(date = today)
                val tasksTotal = if (session.todayTasks.isNotEmpty()) {
                    session.todayTasks.size
                } else {
                    existingLog.tasksTotal
                }
                val tasksCompleted = if (session.todayTasks.isNotEmpty()) {
                    session.todayTasks.count { it.isCompleted }
                } else {
                    existingLog.tasksCompleted
                }
                val updatedStudyMinutes = existingLog.studyMinutesLogged + draft.durationMinutes

                val evaluatedState = streakEngine.evaluateDailyState(
                    tasksTotal = tasksTotal,
                    tasksCompleted = tasksCompleted,
                    studyMinutesLogged = updatedStudyMinutes,
                )
                val previousState = existingLog.streakState
                val effectiveState = maxStreakTier(previousState, evaluatedState)

                val updatedLog = existingLog.copy(
                    tasksTotal = tasksTotal,
                    tasksCompleted = tasksCompleted,
                    studyMinutesLogged = updatedStudyMinutes,
                    streakState = effectiveState,
                    blazeBonusAwarded = existingLog.blazeBonusAwarded || effectiveState == StreakState.BLAZE,
                )

                val initialProfile = session.profile ?: UserProfile(
                    uid = uid,
                    displayName = session.user.displayName,
                    photoUrl = session.user.photoUrl,
                )
                var workingProfile = initialProfile

                val newlyQualifiedSpark = previousState == StreakState.NONE &&
                    (effectiveState == StreakState.SPARK || effectiveState == StreakState.BLAZE)
                val newlyQualifiedBlaze = previousState != StreakState.BLAZE &&
                    effectiveState == StreakState.BLAZE

                // Credit newly qualified Spark/Blaze day or upgrade Spark -> Blaze without double-incrementing streak.
                if (newlyQualifiedSpark) {
                    val qualified = streakEngine.recordQualifiedDay(workingProfile, effectiveState)
                    workingProfile = qualified.updatedProfile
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
                }

                val baseWithDeepFocus = xpRankEngine.studySessionBaseXp(
                    durationMinutes = draft.durationMinutes,
                    deepFocusEarned = draft.deepFocusEarned,
                )
                val xpCalc = xpRankEngine.calculateXp(
                    baseXp = baseWithDeepFocus,
                    profile = workingProfile,
                    isBlazeActive = effectiveState == StreakState.BLAZE,
                    nowEpochMs = nowMs,
                )
                val xpAward = xpRankEngine.applyXp(workingProfile, xpCalc.totalXp.toLong())
                workingProfile = xpAward.updatedProfile

                val studySession = StudySession(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    bookId = target.bookId,
                    linkedEntityId = target.linkedEntityId,
                    mode = control.mode,
                    durationMinutes = draft.durationMinutes,
                    deepFocusEarned = draft.deepFocusEarned,
                    tag = draft.selectedTag,
                    note = draft.note.trim().ifEmpty { null },
                    xpEarned = xpCalc.totalXp,
                )

                studyRepository.logStudySession(uid, studySession)
                dailyLogRepository.upsertDailyLog(uid, updatedLog)
                userProfileRepository.upsertProfile(uid, workingProfile)

                widgetStateUpdater.updateLiveState(
                    currentStreak = workingProfile.currentStreak,
                    streakState = effectiveState,
                )

                gamificationTracker.recordProgress(
                    GamificationAction(
                        uid = uid,
                        today = today,
                        nowEpochMs = nowMs,
                        profileBeforeAction = initialProfile,
                        profileAfterPrimaryAction = workingProfile,
                        isBlazeActive = effectiveState == StreakState.BLAZE,
                        primaryXpAdded = xpAward.xpAdded,
                        studyMinutesLoggedDelta = draft.durationMinutes,
                        sparkQualifiedToday = newlyQualifiedSpark,
                        blazeQualifiedToday = newlyQualifiedBlaze,
                    ),
                )

                feedbackController.performSuccess()
                stopTicker()
                controlState.update {
                    it.copy(
                        phase = FocusTimerPhase.IDLE,
                        accumulatedElapsedMs = 0L,
                        runningSinceEpochMs = null,
                        displayElapsedMs = 0L,
                        deepFocusEarned = true,
                        showDiscardPrompt = false,
                        postSessionDraft = null,
                        sessionSaved = true,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                controlState.update { state ->
                    state.copy(postSessionDraft = state.postSessionDraft?.copy(isSaving = false))
                }
            }
        }
    }

    // endregion

    private fun completePomodoro(targetMs: Long, deepFocusEarned: Boolean) {
        stopTicker()
        val minutes = (targetMs / 60_000L).toInt().coerceAtLeast(1)
        val current = controlState.value
        val draft = buildPostSessionDraft(
            durationMinutes = minutes,
            deepFocusEarned = deepFocusEarned,
            selectedTarget = resolveSelectedTarget(current.selectedTargetId),
        )
        feedbackController.performSuccess()
        controlState.update {
            it.copy(
                phase = FocusTimerPhase.COMPLETED,
                accumulatedElapsedMs = targetMs,
                runningSinceEpochMs = null,
                displayElapsedMs = targetMs,
                showDiscardPrompt = false,
                postSessionDraft = draft,
            )
        }
    }

    private fun buildPostSessionDraft(
        durationMinutes: Int,
        deepFocusEarned: Boolean,
        selectedTarget: FocusStudyTarget,
    ): PostSessionLogDraft {
        val session = latestSession
        val existingLog = session?.dailyLog
        val tasksTotal = if (session != null && session.todayTasks.isNotEmpty()) {
            session.todayTasks.size
        } else {
            existingLog?.tasksTotal ?: 0
        }
        val tasksCompleted = if (session != null && session.todayTasks.isNotEmpty()) {
            session.todayTasks.count { it.isCompleted }
        } else {
            existingLog?.tasksCompleted ?: 0
        }
        val previousState = existingLog?.streakState ?: StreakState.NONE
        val projectedMinutes = (existingLog?.studyMinutesLogged ?: 0) + durationMinutes
        val evaluatedState = streakEngine.evaluateDailyState(
            tasksTotal = tasksTotal,
            tasksCompleted = tasksCompleted,
            studyMinutesLogged = projectedMinutes,
        )
        val projectedState = maxStreakTier(previousState, evaluatedState)

        val profile = session?.profile ?: UserProfile(uid = session?.user?.uid.orEmpty())
        val isBlazeActive = projectedState == StreakState.BLAZE
        val isBoosterActive = xpRankEngine.isXpBoosterActive(profile, clockProvider.nowEpochMs())

        val baseMinutesXp = xpRankEngine.studySessionBaseXp(durationMinutes, deepFocusEarned = false)
        val baseWithDeepFocus = xpRankEngine.studySessionBaseXp(durationMinutes, deepFocusEarned = deepFocusEarned)
        val deepFocusBonusXp = (baseWithDeepFocus - baseMinutesXp).coerceAtLeast(0)
        val xpCalc = xpRankEngine.calculateXp(
            baseXp = baseWithDeepFocus,
            isBlazeActive = isBlazeActive,
            isBoosterActive = isBoosterActive,
        )

        return PostSessionLogDraft(
            durationMinutes = durationMinutes,
            deepFocusEarned = deepFocusEarned,
            selectedTag = selectedTarget.suggestedTag,
            note = "",
            xpPreview = FocusXpPreview(
                baseMinutesXp = baseMinutesXp,
                deepFocusBonusXp = deepFocusBonusXp,
                blazeBonusXp = xpCalc.blazeBonusXp,
                boosterBonusXp = xpCalc.boosterBonusXp,
                totalXp = xpCalc.totalXp,
                isBlazeActive = isBlazeActive,
                isBoosterActive = isBoosterActive,
                willUnlockSpark = previousState == StreakState.NONE && projectedState == StreakState.SPARK,
                willUnlockBlaze = previousState != StreakState.BLAZE && projectedState == StreakState.BLAZE,
            ),
        )
    }

    private fun buildAvailableTargets(session: FocusSessionData): List<FocusStudyTarget> {
        val booksById = session.books.associateBy { it.id }
        val targets = mutableListOf<FocusStudyTarget>()

        // 1. Upcoming Exam Chapters
        session.exams
            .filter { it.status == ExamStatus.UPCOMING }
            .sortedBy { it.examDate }
            .forEach { exam ->
                val book = booksById[exam.bookId]
                val chaptersByIndex = book?.chapters?.associateBy { it.index }.orEmpty()
                val examLabel = exam.title.trim().ifEmpty { book?.name ?: "Exam" }
                exam.chapters.sortedBy { it.chapterIndex }.forEach { chapterProgress ->
                    val chapterTitle = chaptersByIndex[chapterProgress.chapterIndex]?.title
                        ?: "Chapter ${chapterProgress.chapterIndex}"
                    val suggestedTag = when {
                        !chapterProgress.read -> StudySessionTag.READING
                        !chapterProgress.practice -> StudySessionTag.PRACTICE
                        else -> StudySessionTag.REVIEW
                    }
                    targets += FocusStudyTarget(
                        id = "exam_${exam.id}_${chapterProgress.chapterIndex}",
                        kind = FocusTargetKind.EXAM_CHAPTER,
                        title = chapterTitle,
                        subtitle = examLabel,
                        bookId = exam.bookId,
                        linkedEntityId = StudyViewModel.examStageSourceId(exam.id, chapterProgress.chapterIndex),
                        colorKey = book?.colorKey ?: SubjectColorPalette.PURPLE,
                        suggestedTag = suggestedTag,
                    )
                }
            }

        // 2. Active Homework
        session.homework
            .filterNot { it.isCompleted }
            .sortedBy { it.dueDate }
            .forEach { hw ->
                val book = booksById[hw.bookId]
                targets += FocusStudyTarget(
                    id = "hw_${hw.id}",
                    kind = FocusTargetKind.HOMEWORK,
                    title = hw.title,
                    subtitle = book?.name ?: "Homework",
                    bookId = hw.bookId,
                    linkedEntityId = hw.id,
                    colorKey = book?.colorKey ?: SubjectColorPalette.BLUE,
                    suggestedTag = StudySessionTag.HOMEWORK,
                )
            }

        // 3. Books
        session.books
            .sortedBy { it.name.lowercase() }
            .forEach { book ->
                targets += FocusStudyTarget(
                    id = "book_${book.id}",
                    kind = FocusTargetKind.BOOK,
                    title = book.name,
                    subtitle = "${book.chapters.size} chapters",
                    bookId = book.id,
                    linkedEntityId = null,
                    colorKey = book.colorKey,
                    suggestedTag = StudySessionTag.READING,
                )
            }

        // Always include General Study fallback so the user is never blocked.
        targets += FocusTimerUiState.GENERAL_STUDY_TARGET
        return targets
    }

    private fun resolveSelectedTarget(selectedTargetId: String?): FocusStudyTarget {
        return latestTargets.firstOrNull { it.id == selectedTargetId }
            ?: latestTargets.firstOrNull()
            ?: FocusTimerUiState.GENERAL_STUDY_TARGET
    }

    private fun computeElapsedMs(state: TimerControlState, nowMs: Long): Long {
        val runningSince = state.runningSinceEpochMs
        return if (state.phase == FocusTimerPhase.RUNNING && runningSince != null) {
            state.accumulatedElapsedMs + (nowMs - runningSince).coerceAtLeast(0L)
        } else {
            state.accumulatedElapsedMs
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                syncElapsedTime()
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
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

    override fun onCleared() {
        stopTicker()
        super.onCleared()
    }

    companion object {
        private const val TICK_INTERVAL_MS = 250L
        private const val MAX_NOTE_LENGTH = 120
    }
}
