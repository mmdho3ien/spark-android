package com.spark.app.feature.today

import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.ProjectTask
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Result of synchronizing a linked [TodayTask] completion back to its source Study or Project entity.
 */
data class TaskSourceSyncResult(
    val projectClearedTitle: String? = null,
)

/**
 * Handles bidirectional synchronization between pinned [TodayTask] items and their origin
 * entities in [StudyRepository] (Homework / Exam Chapter Stage) and [ProjectRepository] (Project Task),
 * plus shared session-level XP deduplication so toggling a linked task from either screen never
 * double-awards task XP.
 */
@Singleton
class TodayTaskSyncDelegate @Inject constructor(
    private val studyRepository: StudyRepository,
    private val projectRepository: ProjectRepository,
    private val todayTaskRepository: TodayTaskRepository,
) {

    private val awardedXpKeys = mutableSetOf<String>()

    /**
     * Claims the one-time session XP award for [canonicalKey], returning `true` only on the first claim.
     */
    fun claimTaskXpIfFirst(canonicalKey: String): Boolean = synchronized(awardedXpKeys) {
        awardedXpKeys.add(canonicalKey)
    }

    /**
     * Clears in-memory session XP deduplication keys on sign-out / account switch.
     */
    fun clearSessionDeduplication() {
        synchronized(awardedXpKeys) {
            awardedXpKeys.clear()
        }
    }

    /**
     * Resolves a canonical XP deduplication key for [task] that matches across Today, Projects, and Study.
     */
    fun canonicalXpKeyForTodayTask(task: TodayTask): String = when (task.sourceType) {
        TaskSourceType.PROJECT_TASK -> {
            val (projectId, taskId) = parseCompositeId(task.sourceId)
            if (!projectId.isNullOrBlank() && !taskId.isNullOrBlank()) {
                projectTaskXpKey(projectId, taskId)
            } else {
                "today:${task.id}"
            }
        }
        TaskSourceType.HOMEWORK -> task.sourceId?.takeIf { it.isNotBlank() }?.let { "hw:$it" } ?: "today:${task.id}"
        TaskSourceType.EXAM_STAGE -> {
            val stage = task.examStage
            val (examId, chapter) = parseCompositeId(task.sourceId)
            if (stage != null && !examId.isNullOrBlank() && !chapter.isNullOrBlank()) {
                "exam_stage:$examId:$chapter:${stage.name}"
            } else {
                "today:${task.id}"
            }
        }
        TaskSourceType.MANUAL -> "today:${task.id}"
    }

    /**
     * Finds the [TodayTask] in [todayTasks] linked to [task] in [projectId], if currently pinned today.
     */
    fun findLinkedTodayTask(
        projectId: String,
        task: ProjectTask,
        todayTasks: List<TodayTask>,
    ): TodayTask? {
        val compositeId = projectTaskSourceId(projectId, task.id)
        return todayTasks.firstOrNull { todayTask ->
            todayTask.id == task.linkedTodayTaskId ||
                (todayTask.sourceType == TaskSourceType.PROJECT_TASK && todayTask.sourceId == compositeId)
        }
    }

    /**
     * Pins [task] from [project] into Today's list and stores `linkedTodayTaskId` on the [ProjectTask].
     * Returns the newly created [TodayTask], or `null` if already pinned today.
     */
    suspend fun pinProjectTaskToToday(
        uid: String,
        project: Project,
        task: ProjectTask,
        today: LocalDate,
        currentTodayTasks: List<TodayTask>,
    ): TodayTask? {
        if (findLinkedTodayTask(project.id, task, currentTodayTasks) != null) return null

        val newTodayTask = TodayTask(
            id = UUID.randomUUID().toString(),
            title = task.title,
            size = task.size,
            isCompleted = task.isCompleted,
            sourceType = TaskSourceType.PROJECT_TASK,
            sourceId = projectTaskSourceId(project.id, task.id),
            colorKey = project.colorKey,
            createdDate = today,
        )
        todayTaskRepository.upsertTask(uid, newTodayTask)

        val updatedTasks = project.tasks.map { existing ->
            if (existing.id == task.id) existing.copy(linkedTodayTaskId = newTodayTask.id) else existing
        }
        projectRepository.upsertProject(uid, project.copy(tasks = updatedTasks))
        return newTodayTask
    }

    /**
     * Unpins [task] from Today's list by deleting the linked [TodayTask] (if present today)
     * and clearing `linkedTodayTaskId` on the [ProjectTask].
     * Returns the removed [TodayTask], or `null` if none existed in [currentTodayTasks].
     */
    suspend fun unpinProjectTaskFromToday(
        uid: String,
        project: Project,
        task: ProjectTask,
        currentTodayTasks: List<TodayTask>,
    ): TodayTask? {
        val linkedTodayTask = findLinkedTodayTask(project.id, task, currentTodayTasks)
        if (linkedTodayTask != null) {
            todayTaskRepository.deleteTask(uid, linkedTodayTask.id)
        }
        if (task.linkedTodayTaskId != null) {
            val updatedTasks = project.tasks.map { existing ->
                if (existing.id == task.id) existing.copy(linkedTodayTaskId = null) else existing
            }
            projectRepository.upsertProject(uid, project.copy(tasks = updatedTasks))
        }
        return linkedTodayTask
    }

    /**
     * Propagates completion status from a [ProjectTask] to its linked [TodayTask] if pinned today.
     * Returns the updated [TodayTask] if a change was written, or `null` otherwise.
     */
    suspend fun syncProjectTaskCompletionToToday(
        uid: String,
        projectId: String,
        task: ProjectTask,
        completed: Boolean,
        currentTodayTasks: List<TodayTask>,
    ): TodayTask? {
        val linked = findLinkedTodayTask(projectId, task, currentTodayTasks) ?: return null
        if (linked.isCompleted == completed) return null
        val updated = linked.copy(isCompleted = completed)
        todayTaskRepository.upsertTask(uid, updated)
        return updated
    }

    /**
     * Removes any linked [TodayTask] when a [ProjectTask] is deleted.
     */
    suspend fun removeLinkedTodayTaskForProjectTask(
        uid: String,
        projectId: String,
        task: ProjectTask,
        currentTodayTasks: List<TodayTask>,
    ): TodayTask? {
        val linked = findLinkedTodayTask(projectId, task, currentTodayTasks) ?: return null
        todayTaskRepository.deleteTask(uid, linked.id)
        return linked
    }

    /**
     * Removes all [TodayTask] entries linked to any task of [project] when the project is deleted.
     */
    suspend fun removeLinkedTodayTasksForProject(
        uid: String,
        project: Project,
        currentTodayTasks: List<TodayTask>,
    ): List<TodayTask> {
        val linkedIds = project.tasks.mapNotNull { it.linkedTodayTaskId }.toSet()
        val sourcePrefix = "${project.id}:"
        val matching = currentTodayTasks.filter { todayTask ->
            todayTask.id in linkedIds ||
                (todayTask.sourceType == TaskSourceType.PROJECT_TASK &&
                    todayTask.sourceId?.startsWith(sourcePrefix) == true)
        }
        matching.forEach { todayTaskRepository.deleteTask(uid, it.id) }
        return matching
    }

    /**
     * Updates the `colorKey` on any pinned [TodayTask] items belonging to [project] when edited.
     */
    suspend fun syncProjectColorToToday(
        uid: String,
        project: Project,
        newColorKey: String,
        currentTodayTasks: List<TodayTask>,
    ) {
        val linkedIds = project.tasks.mapNotNull { it.linkedTodayTaskId }.toSet()
        val sourcePrefix = "${project.id}:"
        currentTodayTasks
            .filter { todayTask ->
                (todayTask.id in linkedIds ||
                    (todayTask.sourceType == TaskSourceType.PROJECT_TASK &&
                        todayTask.sourceId?.startsWith(sourcePrefix) == true)) &&
                    todayTask.colorKey != newColorKey
            }
            .forEach { todayTask ->
                todayTaskRepository.upsertTask(uid, todayTask.copy(colorKey = newColorKey))
            }
    }

    /**
     * Propagates completion status from a [TodayTask] back to its linked Study or Project item.
     * Safe no-op for [TaskSourceType.MANUAL] tasks or missing source documents.
     */
    suspend fun syncCompletion(
        uid: String,
        task: TodayTask,
        completed: Boolean,
    ): TaskSourceSyncResult {
        return when (task.sourceType) {
            TaskSourceType.MANUAL -> TaskSourceSyncResult()
            TaskSourceType.HOMEWORK -> {
                syncHomeworkCompletion(uid = uid, task = task, completed = completed)
                TaskSourceSyncResult()
            }
            TaskSourceType.EXAM_STAGE -> {
                syncExamStageCompletion(uid = uid, task = task, completed = completed)
                TaskSourceSyncResult()
            }
            TaskSourceType.PROJECT_TASK -> {
                syncProjectTaskCompletion(uid = uid, task = task, completed = completed)
            }
        }
    }

    /**
     * Unpins a [TodayTask] from its linked Homework or Project task by clearing `linkedTodayTaskId`
     * without deleting the underlying source item.
     */
    suspend fun unpinSourceLink(
        uid: String,
        task: TodayTask,
    ) {
        when (task.sourceType) {
            TaskSourceType.MANUAL,
            TaskSourceType.EXAM_STAGE,
            -> Unit

            TaskSourceType.HOMEWORK -> {
                val homeworkList = studyRepository.observeHomework(uid)
                    .catch { emit(emptyList()) }
                    .first()
                val match = homeworkList.firstOrNull {
                    it.id == task.sourceId || it.linkedTodayTaskId == task.id
                } ?: return
                studyRepository.upsertHomework(uid, match.copy(linkedTodayTaskId = null))
            }

            TaskSourceType.PROJECT_TASK -> {
                val projects = projectRepository.observeProjects(uid)
                    .catch { emit(emptyList()) }
                    .first()
                val (parsedProjectId, parsedTaskId) = parseCompositeId(task.sourceId)
                val targetProject = projects.firstOrNull { project ->
                    (parsedProjectId != null && project.id == parsedProjectId) ||
                        project.tasks.any { it.linkedTodayTaskId == task.id || it.id == parsedTaskId }
                } ?: return

                var changed = false
                val updatedTasks = targetProject.tasks.map { projectTask ->
                    if (projectTask.linkedTodayTaskId == task.id ||
                        (parsedTaskId != null && projectTask.id == parsedTaskId)
                    ) {
                        changed = true
                        projectTask.copy(linkedTodayTaskId = null)
                    } else {
                        projectTask
                    }
                }
                if (changed) {
                    projectRepository.upsertProject(uid, targetProject.copy(tasks = updatedTasks))
                }
            }
        }
    }

    private suspend fun syncHomeworkCompletion(
        uid: String,
        task: TodayTask,
        completed: Boolean,
    ) {
        val homeworkList = studyRepository.observeHomework(uid)
            .catch { emit(emptyList()) }
            .first()
        val match = homeworkList.firstOrNull {
            it.id == task.sourceId || it.linkedTodayTaskId == task.id
        } ?: return
        if (match.isCompleted != completed) {
            studyRepository.upsertHomework(uid, match.copy(isCompleted = completed))
        }
    }

    private suspend fun syncExamStageCompletion(
        uid: String,
        task: TodayTask,
        completed: Boolean,
    ) {
        val stage = task.examStage ?: return
        val (examId, chapterStr) = parseCompositeId(task.sourceId)
        val chapterIndex = chapterStr?.toIntOrNull() ?: return
        if (examId.isNullOrBlank()) return

        val exams = studyRepository.observeExams(uid)
            .catch { emit(emptyList()) }
            .first()
        val exam = exams.firstOrNull { it.id == examId } ?: return

        var changed = false
        val updatedChapters = exam.chapters.map { chapter ->
            if (chapter.chapterIndex == chapterIndex) {
                val updated = when (stage) {
                    ExamStage.READ -> chapter.copy(read = completed)
                    ExamStage.PRACTICE -> chapter.copy(practice = completed)
                    ExamStage.REVIEW -> chapter.copy(review = completed)
                }
                if (updated != chapter) changed = true
                updated
            } else {
                chapter
            }
        }
        if (changed) {
            studyRepository.upsertExam(uid, exam.copy(chapters = updatedChapters))
        }
    }

    private suspend fun syncProjectTaskCompletion(
        uid: String,
        task: TodayTask,
        completed: Boolean,
    ): TaskSourceSyncResult {
        val projects = projectRepository.observeProjects(uid)
            .catch { emit(emptyList()) }
            .first()
        val (parsedProjectId, parsedTaskId) = parseCompositeId(task.sourceId)
        val targetProject = projects.firstOrNull { project ->
            (parsedProjectId != null && project.id == parsedProjectId) ||
                project.tasks.any { it.linkedTodayTaskId == task.id || it.id == parsedTaskId }
        } ?: return TaskSourceSyncResult()

        var changed = false
        val updatedTasks = targetProject.tasks.map { projectTask ->
            if (projectTask.linkedTodayTaskId == task.id ||
                (parsedTaskId != null && projectTask.id == parsedTaskId)
            ) {
                if (projectTask.isCompleted != completed) {
                    changed = true
                    projectTask.copy(isCompleted = completed)
                } else {
                    projectTask
                }
            } else {
                projectTask
            }
        }

        if (!changed) return TaskSourceSyncResult()

        val allTasksCompleted = updatedTasks.isNotEmpty() && updatedTasks.all { it.isCompleted }
        val newlyCleared = allTasksCompleted && !targetProject.isCleared
        val updatedProject = targetProject.copy(
            tasks = updatedTasks,
            isCleared = targetProject.isCleared || allTasksCompleted,
        )
        projectRepository.upsertProject(uid, updatedProject)

        return TaskSourceSyncResult(
            projectClearedTitle = if (newlyCleared) targetProject.title else null,
        )
    }

    private fun parseCompositeId(sourceId: String?): Pair<String?, String?> {
        if (sourceId.isNullOrBlank()) return null to null
        val parts = sourceId.split(":", limit = 2)
        return if (parts.size == 2) {
            parts[0] to parts[1]
        } else {
            null to sourceId
        }
    }

    companion object {
        fun projectTaskSourceId(projectId: String, taskId: String): String = "$projectId:$taskId"
        fun projectTaskXpKey(projectId: String, taskId: String): String = "project_task:$projectId:$taskId"
    }
}
