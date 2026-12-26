package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.GeminiModelSpec
import com.example.data.model.OutputMode
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectStack
import com.example.data.model.PromptSession
import com.example.data.model.PromptTemplate
import com.example.data.model.SessionMessage
import com.example.data.model.StudioProject
import com.example.data.model.TemplateCategory
import com.example.data.model.ThinkingOption
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudioRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your workspace.")
    }

    private fun <T> Flow<T>.logAndRethrowFirestore(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- PROJECTS ---
    fun observeProjects(): Flow<List<StudioProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudioProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestore(uid, path, OperationType.LIST)
        )
    }

    suspend fun createProject(
        name: String,
        description: String,
        stack: ProjectStack,
        defaultModelId: String = GeminiModelSpec.DEFAULT.modelId,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Project name is required." }
            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to description.trim().take(400),
                "stack" to stack.name,
                "defaultModel" to defaultModelId.take(60),
                "fileCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProjectGitHubLink(
        projectId: String,
        repoFullName: String,
        branch: String,
        lastCommitSha: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "githubRepoFullName" to repoFullName.trim().take(140),
                "githubBranch" to branch.trim().take(100),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!lastCommitSha.isNullOrBlank()) {
                payload["lastCommitSha"] = lastCommitSha.trim().take(64)
            }
            docRef.update(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            val projRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = projRef.path
            val filesSnap = projRef.collection("files").get().await()
            val batch = db.batch()
            for (doc in filesSnap.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(projRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PROJECT FILES ---
    fun observeProjectFiles(projectId: String): Flow<List<ProjectFile>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects/$projectId/files"
        emitAll(
            db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("files")
                .orderBy("path", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProjectFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestore(uid, path, OperationType.LIST)
        )
    }

    suspend fun saveProjectFile(
        projectId: String,
        existingFileId: String? = null,
        path: String,
        language: String,
        content: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/files"
        return try {
            val uid = requireUserId()
            val cleanPath = path.trim().trimStart('/').take(200)
            require(cleanPath.isNotEmpty()) { "File path is required." }
            val cleanLang = language.trim().ifBlank { "text" }.take(40)
            val cleanContent = content.take(800_000)

            val projRef = db.collection("users").document(uid).collection("projects").document(projectId)
            val filesCol = projRef.collection("files")

            if (!existingFileId.isNullOrBlank()) {
                val fileRef = filesCol.document(existingFileId)
                docPath = fileRef.path
                fileRef.update(
                    mapOf(
                        "path" to cleanPath,
                        "language" to cleanLang,
                        "content" to cleanContent,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(existingFileId)
            } else {
                // Upsert if a file with exact same path already exists
                val dupSnap = filesCol.whereEqualTo("path", cleanPath).limit(1).get().await()
                val existingDoc = dupSnap.documents.firstOrNull()
                if (existingDoc != null) {
                    docPath = existingDoc.reference.path
                    existingDoc.reference.update(
                        mapOf(
                            "language" to cleanLang,
                            "content" to cleanContent,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    Result.success(existingDoc.id)
                } else {
                    val fileRef = filesCol.document()
                    docPath = fileRef.path
                    val batch = db.batch()
                    batch.set(
                        fileRef,
                        mapOf(
                            "userId" to uid,
                            "projectId" to projectId,
                            "path" to cleanPath,
                            "language" to cleanLang,
                            "content" to cleanContent,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.update(
                        projRef,
                        mapOf(
                            "fileCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.commit().await()
                    Result.success(fileRef.id)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProjectFile(projectId: String, fileId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/files/$fileId"
        return try {
            val uid = requireUserId()
            val projRef = db.collection("users").document(uid).collection("projects").document(projectId)
            val fileRef = projRef.collection("files").document(fileId)
            docPath = fileRef.path
            val batch = db.batch()
            batch.delete(fileRef)
            batch.update(
                projRef,
                mapOf(
                    "fileCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PROMPT SESSIONS & MESSAGES ---
    fun observeSessions(): Flow<List<PromptSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/sessions"
        emitAll(
            db.collection("users").document(uid).collection("sessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PromptSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestore(uid, path, OperationType.LIST)
        )
    }

    suspend fun loadSessionMessages(sessionId: String): Result<List<SessionMessage>> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId/messages"
        return try {
            val uid = requireUserId()
            val snap = db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .await()
            Result.success(
                snap.toObjects(SessionMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveSessionWithMessages(
        sessionId: String?,
        projectId: String?,
        title: String,
        modelName: String,
        thinkingOption: ThinkingOption,
        systemInstruction: String,
        temperature: Double,
        outputMode: OutputMode,
        messages: List<SessionMessage>,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Untitled Session" }.take(120)
            val sessionsCol = db.collection("users").document(uid).collection("sessions")
            val sessionRef = if (!sessionId.isNullOrBlank()) {
                sessionsCol.document(sessionId)
            } else {
                sessionsCol.document()
            }
            docPath = sessionRef.path

            val safeCount = messages.size.toLong().coerceIn(0L, 1000L)
            if (sessionId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "title" to cleanTitle,
                    "modelName" to modelName.take(60),
                    "thinkingLevel" to thinkingOption.wireName,
                    "systemInstruction" to systemInstruction.take(8000),
                    "temperature" to temperature.coerceIn(0.0, 2.0),
                    "outputMode" to outputMode.name,
                    "messageCount" to safeCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                sessionRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "projectId" to projectId,
                    "title" to cleanTitle,
                    "modelName" to modelName.take(60),
                    "thinkingLevel" to thinkingOption.wireName,
                    "systemInstruction" to systemInstruction.take(8000),
                    "temperature" to temperature.coerceIn(0.0, 2.0),
                    "outputMode" to outputMode.name,
                    "messageCount" to safeCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                sessionRef.update(payload).await()
            }

            // Replace messages cleanly
            val msgCol = sessionRef.collection("messages")
            val existingSnap = msgCol.get().await()
            val batch = db.batch()
            for (doc in existingSnap.documents) {
                batch.delete(doc.reference)
            }
            for (msg in messages.takeLast(200)) {
                val msgRef = msgCol.document()
                val msgMap = mapOf(
                    "userId" to uid,
                    "sessionId" to sessionRef.id,
                    "role" to if (msg.role == "model") "model" else "user",
                    "text" to msg.text.take(100_000),
                    "modelName" to msg.modelName?.take(60),
                    "hasImage" to msg.hasImage,
                    "latencyMs" to msg.latencyMs.coerceIn(0L, 300_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(msgRef, msgMap)
            }
            batch.commit().await()
            Result.success(sessionRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = ref.path
            val msgs = ref.collection("messages").get().await()
            val batch = db.batch()
            for (doc in msgs.documents) batch.delete(doc.reference)
            batch.delete(ref)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PROMPT TEMPLATES ---
    fun observeTemplates(): Flow<List<PromptTemplate>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/templates"
        emitAll(
            db.collection("users").document(uid).collection("templates")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PromptTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestore(uid, path, OperationType.LIST)
        )
    }

    suspend fun saveTemplate(
        existingId: String? = null,
        title: String,
        category: TemplateCategory,
        promptText: String,
        systemInstruction: String,
        recommendedModel: String,
        outputMode: OutputMode,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanPrompt = promptText.trim().take(16_000)
            require(cleanTitle.isNotEmpty() && cleanPrompt.isNotEmpty()) {
                "Title and prompt text are required."
            }
            val col = db.collection("users").document(uid).collection("templates")
            if (!existingId.isNullOrBlank()) {
                val ref = col.document(existingId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "promptText" to cleanPrompt,
                        "systemInstruction" to systemInstruction.trim().take(8000),
                        "recommendedModel" to recommendedModel.take(60),
                        "outputMode" to outputMode.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(existingId)
            } else {
                val ref = col.document()
                docPath = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "category" to category.name,
                        "promptText" to cleanPrompt,
                        "systemInstruction" to systemInstruction.trim().take(8000),
                        "recommendedModel" to recommendedModel.take(60),
                        "outputMode" to outputMode.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(ref.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTemplate(templateId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("templates").document(templateId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- LIVE FIRESTORE DATABASE BROWSER (users/{uid}/{collection}) ---
    suspend fun listUserCollectionDocs(collectionName: String): Result<List<StudioDbDoc>> {
        val safeCol = collectionName.lowercase().takeIf { it in ALLOWED_BROWSER_COLLECTIONS }
            ?: return Result.failure(IllegalArgumentException("Unsupported collection: $collectionName"))
        val uid = requireUserId()
        val path = "users/$uid/$safeCol"
        return try {
            val snap = db.collection("users").document(uid).collection(safeCol)
                .limit(50)
                .get()
                .await()
            val docs = snap.documents.map { doc ->
                val dataMap = doc.data.orEmpty().mapValues { (_, v) ->
                    when (v) {
                        is com.google.firebase.Timestamp -> v.toDate().toString()
                        else -> v
                    }
                }
                val title = (doc.getString("name") ?: doc.getString("title") ?: doc.id).take(80)
                StudioDbDoc(
                    id = doc.id,
                    collection = safeCol,
                    displayTitle = title,
                    fields = dataMap,
                )
            }
            Result.success(docs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserCollectionDoc(collectionName: String, docId: String): Result<Unit> {
        val safeCol = collectionName.lowercase().takeIf { it in ALLOWED_BROWSER_COLLECTIONS }
            ?: return Result.failure(IllegalArgumentException("Unsupported collection: $collectionName"))
        val uid = requireUserId()
        val path = "users/$uid/$safeCol/$docId"
        return try {
            db.collection("users").document(uid).collection(safeCol).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        val ALLOWED_BROWSER_COLLECTIONS = listOf("projects", "sessions", "templates")
    }
}

data class StudioDbDoc(
    val id: String,
    val collection: String,
    val displayTitle: String,
    val fields: Map<String, Any?>,
)
