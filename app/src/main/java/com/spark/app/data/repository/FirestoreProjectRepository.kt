package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.ProjectDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeDocument
import com.spark.app.data.remote.observeList
import com.spark.app.domain.model.Project
import com.spark.app.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreProjectRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ProjectRepository {

    override fun observeProjects(uid: String): Flow<List<Project>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.PROJECTS)
            .observeList { snapshot ->
                snapshot.toObject(ProjectDto::class.java)?.toDomain(id = snapshot.id)
            }

    override fun observeProject(uid: String, projectId: String): Flow<Project?> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.PROJECTS)
            .document(projectId)
            .observeDocument { snapshot ->
                snapshot.toObject(ProjectDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertProject(uid: String, project: Project) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.PROJECTS,
        )
        val docRef = if (project.id.isBlank()) collection.document() else collection.document(project.id)
        docRef.set(project.toDto(), SetOptions.merge())
    }

    override suspend fun deleteProject(uid: String, projectId: String) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.PROJECTS)
            .document(projectId)
            .delete()
    }
}
