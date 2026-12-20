package com.spark.app.feature.study

import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.domain.model.StudySessionTag
import com.spark.app.domain.model.StudyTimerMode

enum class FocusTimerPhase {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
}

enum class FocusTargetKind(val sectionLabel: String) {
    EXAM_CHAPTER("EXAM CHAPTERS"),
    HOMEWORK("HOMEWORK"),
    BOOK("BOOKS"),
    GENERAL("GENERAL"),
}

/**
 * Study item linked to a Focus Timer session (Book, Homework, Exam Chapter, or General fallback).
 */
data class FocusStudyTarget(
    val id: String,
    val kind: FocusTargetKind,
    val title: String,
    val subtitle: String,
    val bookId: String,
    val linkedEntityId: String? = null,
    val colorKey: String = SubjectColorPalette.PURPLE,
    val suggestedTag: StudySessionTag = StudySessionTag.READING,
)

/**
 * Live XP breakdown shown in the 5-second post-session log sheet.
 */
data class FocusXpPreview(
    val baseMinutesXp: Int,
    val deepFocusBonusXp: Int,
    val blazeBonusXp: Int,
    val boosterBonusXp: Int,
    val totalXp: Int,
    val isBlazeActive: Boolean,
    val isBoosterActive: Boolean,
    val willUnlockSpark: Boolean,
    val willUnlockBlaze: Boolean,
)

/**
 * Draft payload for the 5-second post-session log sheet.
 */
data class PostSessionLogDraft(
    val durationMinutes: Int,
    val deepFocusEarned: Boolean,
    val selectedTag: StudySessionTag,
    val note: String = "",
    val xpPreview: FocusXpPreview,
    val isSaving: Boolean = false,
)

data class FocusTimerUiState(
    val isLoading: Boolean = true,
    val phase: FocusTimerPhase = FocusTimerPhase.IDLE,
    val mode: StudyTimerMode = StudyTimerMode.POMODORO,
    val pomodoroMinutes: Int = DEFAULT_POMODORO_MINUTES,
    val elapsedMs: Long = 0L,
    val deepFocusEarned: Boolean = true,
    val selectedTarget: FocusStudyTarget = GENERAL_STUDY_TARGET,
    val availableTargets: List<FocusStudyTarget> = listOf(GENERAL_STUDY_TARGET),
    val todayStudyMinutesLogged: Int = 0,
    val showTargetPicker: Boolean = false,
    val showDiscardPrompt: Boolean = false,
    val postSessionDraft: PostSessionLogDraft? = null,
    val sessionSaved: Boolean = false,
) {
    val pomodoroTargetMs: Long
        get() = pomodoroMinutes * 60_000L

    val remainingMs: Long
        get() = (pomodoroTargetMs - elapsedMs).coerceAtLeast(0L)

    val progressFraction: Float
        get() = if (mode == StudyTimerMode.POMODORO && pomodoroTargetMs > 0L) {
            (elapsedMs.toFloat() / pomodoroTargetMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val loggedWholeMinutes: Int
        get() = (elapsedMs / 60_000L).toInt()

    val formattedTimerText: String
        get() = when (mode) {
            StudyTimerMode.POMODORO -> {
                val displaySeconds = if (phase == FocusTimerPhase.IDLE) {
                    pomodoroMinutes * 60L
                } else {
                    (remainingMs + 999L) / 1_000L
                }
                formatDurationSeconds(displaySeconds)
            }

            StudyTimerMode.STOPWATCH -> {
                formatDurationSeconds(elapsedMs / 1_000L)
            }
        }

    companion object {
        const val MIN_POMODORO_MINUTES = 15
        const val MAX_POMODORO_MINUTES = 90
        const val DEFAULT_POMODORO_MINUTES = 25
        const val GENERAL_STUDY_BOOK_ID = "general"

        val GENERAL_STUDY_TARGET = FocusStudyTarget(
            id = "target_general",
            kind = FocusTargetKind.GENERAL,
            title = "General Study",
            subtitle = "Open focus session",
            bookId = GENERAL_STUDY_BOOK_ID,
            linkedEntityId = null,
            colorKey = SubjectColorPalette.PURPLE,
            suggestedTag = StudySessionTag.READING,
        )
    }
}

fun formatDurationSeconds(totalSeconds: Long): String {
    val clamped = totalSeconds.coerceAtLeast(0L)
    val hours = clamped / 3_600L
    val minutes = (clamped % 3_600L) / 60L
    val seconds = clamped % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

fun StudySessionTag.displayLabel(): String = when (this) {
    StudySessionTag.READING -> "Reading"
    StudySessionTag.PRACTICE -> "Practice"
    StudySessionTag.REVIEW -> "Review"
    StudySessionTag.HOMEWORK -> "Homework"
}
