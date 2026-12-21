package com.spark.app.feature.projects

import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.ProjectTask
import com.spark.app.domain.model.TaskSize
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class ProjectDeadlineTier {
    NONE,
    NORMAL,
    DUE_SOON,
    OVERDUE,
}

data class ProjectTaskUiState(
    val task: ProjectTask,
    val isPinnedToday: Boolean,
    val xpValue: Int,
)

data class ProjectCardUiState(
    val project: Project,
    val completedCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
    val isFullyCompleted: Boolean,
    val deadlineLabel: String?,
    val deadlineTier: ProjectDeadlineTier,
    val tasks: List<ProjectTaskUiState>,
)

data class ProjectEditorDraft(
    val editingProjectId: String? = null,
    val title: String = "",
    val colorKey: String = SubjectColorPalette.BLUE,
    val hasDeadline: Boolean = false,
    val deadlineDaysFromToday: Int = 7,
) {
    val isEditing: Boolean get() = editingProjectId != null
    val canSubmit: Boolean get() = title.trim().isNotEmpty()

    fun resolveDeadline(today: LocalDate): LocalDate? =
        if (hasDeadline) today.plusDays(deadlineDaysFromToday.toLong()) else null
}

data class QuickAddProjectTaskDraft(
    val title: String = "",
    val size: TaskSize = TaskSize.S,
) {
    val canSubmit: Boolean get() = title.trim().isNotEmpty()
}

data class ProjectBannerMessage(
    val id: Long,
    val title: String,
    val subtitle: String,
    val isClearBonus: Boolean = false,
)

data class ProjectsUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val activeProjects: List<ProjectCardUiState> = emptyList(),
    val completedProjects: List<ProjectCardUiState> = emptyList(),
    val completedSectionExpanded: Boolean = true,
    val projectEditorDraft: ProjectEditorDraft? = null,
    val quickAddTaskDraft: QuickAddProjectTaskDraft = QuickAddProjectTaskDraft(),
    val bannerMessage: ProjectBannerMessage? = null,
) {
    val allProjectsById: Map<String, ProjectCardUiState>
        get() = (activeProjects + completedProjects).associateBy { it.project.id }
}

private val shortProjectDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

fun formatShortProjectDate(date: LocalDate): String = date.format(shortProjectDateFormatter)

fun formatProjectDeadline(
    deadline: LocalDate?,
    today: LocalDate,
    isCompleted: Boolean = false,
): Pair<String?, ProjectDeadlineTier> {
    if (deadline == null) return null to ProjectDeadlineTier.NONE
    if (isCompleted) return formatShortProjectDate(deadline) to ProjectDeadlineTier.NORMAL

    val daysLeft = ChronoUnit.DAYS.between(today, deadline).toInt()
    return when {
        daysLeft < 0 -> {
            val overdueDays = -daysLeft
            "${overdueDays}d overdue" to ProjectDeadlineTier.OVERDUE
        }
        daysLeft == 0 -> "Due today" to ProjectDeadlineTier.DUE_SOON
        daysLeft == 1 -> "Due tomorrow" to ProjectDeadlineTier.DUE_SOON
        daysLeft == 2 -> "2d left" to ProjectDeadlineTier.DUE_SOON
        else -> "${formatShortProjectDate(deadline)} · ${daysLeft}d left" to ProjectDeadlineTier.NORMAL
    }
}
