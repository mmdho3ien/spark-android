package com.spark.app.domain.repository

import com.spark.app.domain.model.Project
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun observeProjects(uid: String): Flow<List<Project>>
    fun observeProject(uid: String, projectId: String): Flow<Project?>
    suspend fun upsertProject(uid: String, project: Project)
    suspend fun deleteProject(uid: String, projectId: String)
}
