package com.spark.app.feature.today

import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.StudyRepository
import kotlinx.coroutines.flow.first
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
 * entities in [StudyRepository] (Homework / Exam Chapter Stage) and [ProjectRepository] (Project Task).
 */
@Singleton
class TodayTaskSyncDelegate @Inject constructor(
    private val studyRepository: StudyRepository,
    private val projectRepository: ProjectRepository,
) {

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
                val homeworkList = studyRepository.observeHomework(uid).first()
                val match = homeworkList.firstOrNull {
                    it.id == task.sourceId || it.linkedTodayTaskId == task.id
                } ?: return
                studyRepository.upsertHomework(uid, match.copy(linkedTodayTaskId = null))
            }

            TaskSourceType.PROJECT_TASK -> {
                val projects = projectRepository.observeProjects(uid).first()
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
        val homeworkList = studyRepository.observeHomework(uid).first()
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

        val exams = studyRepository.observeExams(uid).first()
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
        val projects = projectRepository.observeProjects(uid).first()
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
}
