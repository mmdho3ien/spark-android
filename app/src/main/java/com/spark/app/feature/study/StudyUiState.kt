package com.spark.app.feature.study

import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.Homework
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

enum class StudySegment(val label: String) {
    EXAMS("Exams"),
    HOMEWORK("Homework"),
    BOOKS("Books"),
}

enum class ReadinessPulseTier {
    AHEAD,
    ON_PACE,
    CRAM_RISK,
}

data class ReadinessPulseUiState(
    val tier: ReadinessPulseTier,
    val badgeLabel: String,
    val countdownLabel: String,
    val daysLeft: Int,
    val completedStages: Int,
    val totalStages: Int,
    val remainingStages: Int,
    val stagesPerDay: Double,
    val progressFraction: Float,
)

/**
 * Pure Readiness Pulse computation: `(Remaining Stages) / (Days Left)`.
 * - `AHEAD` (`#2CE59B`): all stages mastered OR pace `< 1.0 stage/day`
 * - `ON_PACE` (`#9C7CFF`): `1.0 .. 3.0 stages/day`
 * - `CRAM_RISK` (`#FF5C7A`): `daysLeft <= 0` with remaining stages OR pace `> 3.0 stages/day`
 */
fun calculateExamReadinessPulse(
    exam: Exam,
    today: LocalDate,
): ReadinessPulseUiState {
    val totalStages = exam.chapters.size * 3
    val completedStages = exam.chapters.sumOf { chapter ->
        (if (chapter.read) 1 else 0) +
            (if (chapter.practice) 1 else 0) +
            (if (chapter.review) 1 else 0)
    }
    val remainingStages = (totalStages - completedStages).coerceAtLeast(0)
    val daysLeft = ChronoUnit.DAYS.between(today, exam.examDate).toInt()
    val progressFraction = if (totalStages > 0) {
        (completedStages.toFloat() / totalStages.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val stagesPerDay = when {
        remainingStages == 0 -> 0.0
        daysLeft <= 0 -> remainingStages.toDouble()
        else -> remainingStages.toDouble() / daysLeft.toDouble()
    }

    val tier = when {
        remainingStages == 0 -> ReadinessPulseTier.AHEAD
        daysLeft <= 0 -> ReadinessPulseTier.CRAM_RISK
        stagesPerDay < 1.0 -> ReadinessPulseTier.AHEAD
        stagesPerDay > 3.0 -> ReadinessPulseTier.CRAM_RISK
        else -> ReadinessPulseTier.ON_PACE
    }

    val badgeLabel = when (tier) {
        ReadinessPulseTier.AHEAD -> "Ahead"
        ReadinessPulseTier.CRAM_RISK -> "Cram Risk"
        ReadinessPulseTier.ON_PACE -> formatStagesPerDay(stagesPerDay)
    }

    val countdownLabel = when {
        daysLeft < 0 -> "Past due"
        daysLeft == 0 -> "Today"
        daysLeft == 1 -> "Tomorrow"
        else -> "in $daysLeft days"
    }

    return ReadinessPulseUiState(
        tier = tier,
        badgeLabel = badgeLabel,
        countdownLabel = countdownLabel,
        daysLeft = daysLeft,
        completedStages = completedStages,
        totalStages = totalStages,
        remainingStages = remainingStages,
        stagesPerDay = stagesPerDay,
        progressFraction = progressFraction,
    )
}

private fun formatStagesPerDay(stagesPerDay: Double): String {
    val roundedTenths = (stagesPerDay * 10.0).roundToInt() / 10.0
    return if (roundedTenths % 1.0 == 0.0) {
        val whole = roundedTenths.toInt().coerceAtLeast(1)
        if (whole == 1) "1 stage/day" else "$whole stages/day"
    } else {
        "${String.format(Locale.US, "%.1f", roundedTenths)} stages/day"
    }
}

data class ChapterRenameDraft(
    val bookId: String,
    val chapterIndex: Int,
    val title: String,
) {
    val canSave: Boolean get() = title.trim().isNotEmpty()
}

data class BookItemUiState(
    val book: Book,
    val isExpanded: Boolean,
)

data class HomeworkItemUiState(
    val homework: Homework,
    val bookName: String,
    val colorKey: String,
    val dueLabel: String,
    val isOverdue: Boolean,
    val isPinnedToday: Boolean,
)

data class ExamChapterDetailUiState(
    val chapterIndex: Int,
    val chapterTitle: String,
    val read: Boolean,
    val practice: Boolean,
    val review: Boolean,
    val pinnedStagesToday: Set<ExamStage>,
) {
    val completedCount: Int
        get() = (if (read) 1 else 0) + (if (practice) 1 else 0) + (if (review) 1 else 0)

    val isMastered: Boolean
        get() = read && practice && review

    fun isStageCompleted(stage: ExamStage): Boolean = when (stage) {
        ExamStage.READ -> read
        ExamStage.PRACTICE -> practice
        ExamStage.REVIEW -> review
    }
}

data class ExamCardUiState(
    val exam: Exam,
    val displayTitle: String,
    val bookName: String,
    val colorKey: String,
    val examDateLabel: String,
    val readinessPulse: ReadinessPulseUiState,
    val chapters: List<ExamChapterDetailUiState>,
    val isEffectivelyAwaitingScore: Boolean,
)

enum class HomeworkDeadlinePreset(val label: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    CUSTOM("Custom"),
}

data class AddBookDraft(
    val name: String = "",
    val colorKey: String = SubjectColorPalette.BLUE,
    val chapterCount: Int = 8,
) {
    val canSubmit: Boolean get() = name.trim().isNotEmpty() && chapterCount in 1..30
}

data class AddHomeworkDraft(
    val selectedBookId: String = "",
    val title: String = "",
    val deadlinePreset: HomeworkDeadlinePreset = HomeworkDeadlinePreset.TODAY,
    val customOffsetDays: Int = 3,
) {
    val canSubmit: Boolean get() = selectedBookId.isNotBlank() && title.trim().isNotEmpty()

    fun resolveDueDate(today: LocalDate): LocalDate = when (deadlinePreset) {
        HomeworkDeadlinePreset.TODAY -> today
        HomeworkDeadlinePreset.TOMORROW -> today.plusDays(1)
        HomeworkDeadlinePreset.CUSTOM -> today.plusDays(customOffsetDays.coerceIn(2, 60).toLong())
    }
}

data class AddExamDraft(
    val selectedBookId: String = "",
    val title: String = "",
    val selectedChapterIndices: Set<Int> = emptySet(),
    val daysFromToday: Int = 7,
) {
    val canSubmit: Boolean
        get() = selectedBookId.isNotBlank() && selectedChapterIndices.isNotEmpty() && daysFromToday >= 0

    fun resolveExamDate(today: LocalDate): LocalDate =
        today.plusDays(daysFromToday.coerceIn(0, 180).toLong())
}

data class ExamStagePickerDraft(
    val examId: String,
    val chapterIndex: Int,
    val chapterTitle: String,
)

data class LogScoreDraft(
    val examId: String,
    val examTitle: String,
    val bookName: String,
    val colorKey: String,
    val selectedScore: Int = 16,
)

data class StudyBannerMessage(
    val id: Long,
    val title: String,
    val subtitle: String,
    val isXpAccent: Boolean = true,
)

data class StudyUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val selectedSegment: StudySegment = StudySegment.EXAMS,
    val books: List<BookItemUiState> = emptyList(),
    val homeworkItems: List<HomeworkItemUiState> = emptyList(),
    val upcomingExams: List<ExamCardUiState> = emptyList(),
    val awaitingScoreExams: List<ExamCardUiState> = emptyList(),
    val archivedExams: List<ExamCardUiState> = emptyList(),
    val awaitingScoreExpanded: Boolean = true,
    val archivedExpanded: Boolean = false,
    val chapterRenameDraft: ChapterRenameDraft? = null,
    val addBookDraft: AddBookDraft? = null,
    val addHomeworkDraft: AddHomeworkDraft? = null,
    val addExamDraft: AddExamDraft? = null,
    val stagePickerDraft: ExamStagePickerDraft? = null,
    val logScoreDraft: LogScoreDraft? = null,
    val bannerMessage: StudyBannerMessage? = null,
) {
    val allExamsById: Map<String, ExamCardUiState>
        get() = (upcomingExams + awaitingScoreExams + archivedExams).associateBy { it.exam.id }
}

private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

fun formatShortStudyDate(date: LocalDate): String = date.format(shortDateFormatter)

fun formatHomeworkDueBadge(dueDate: LocalDate, today: LocalDate): Pair<String, Boolean> {
    val diff = ChronoUnit.DAYS.between(today, dueDate).toInt()
    return when {
        diff < 0 -> "Overdue" to true
        diff == 0 -> "Today" to false
        diff == 1 -> "Tomorrow" to false
        else -> formatShortStudyDate(dueDate) to false
    }
}

fun ExamStage.displayLabel(): String = when (this) {
    ExamStage.READ -> "Read"
    ExamStage.PRACTICE -> "Practice"
    ExamStage.REVIEW -> "Review"
}
