package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.StudioProject
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class FirestoreOperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

@Keep
@IgnoreExtraProperties
data class CloudProjectRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val aspectRatioId: String = AspectRatioOption.ORIGINAL.id,
    val totalDurationMs: Long = 0L,
    val clipCount: Int = 0,
    val audioTrackTitle: String? = null,
    val audioVolume: Double = 0.8,
    val audioStartOffsetMs: Long = 0L,
    val autoEnhanceExport: Boolean = true,
    val appliedEffects: List<String> = emptyList(),
    val lastPlayheadMs: Long = 0L,
    val selectedClipId: String? = null,
    val timelinePayload: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedTemplateRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Reels",
    val aspectRatioId: String = AspectRatioOption.RATIO_9_16.id,
    val durationMs: Long = 0L,
    val appliedEffects: List<String> = emptyList(),
    val templatePayload: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Cloud Backup & Community Templates repository backed by the provisioned named Firestore database.
 * Every read/write is gated behind Firebase Auth (Google Sign-In via Jetpack Credential Manager)
 * and conforms 1:1 with firestore.rules.
 */
class CloudSyncRepository(context: Context) {

    private val appContext = context.applicationContext
    private val authOrNull: FirebaseAuth?
        get() = runCatching {
            if (com.google.firebase.FirebaseApp.getApps(appContext).isNotEmpty()) {
                FirebaseAuth.getInstance()
            } else null
        }.getOrNull()

    private val firestoreOrNull: FirebaseFirestore?
        get() = runCatching {
            if (com.google.firebase.FirebaseApp.getApps(appContext).isNotEmpty()) {
                FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
            } else null
        }.getOrNull()

    private fun requireUserId(): String =
        authOrNull?.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun requireFirestore(): FirebaseFirestore =
        firestoreOrNull ?: throw IllegalStateException("Cloud database is not initialized yet.")

    private fun handleFirestoreError(
        exception: Exception,
        operationType: FirestoreOperationType,
        path: String
    ): Nothing {
        val currentUser = authOrNull?.currentUser
        val providers = JSONArray().apply {
            currentUser?.providerData?.forEach { info ->
                put(
                    JSONObject().apply {
                        put("providerId", info.providerId)
                        put("displayName", info.displayName)
                        put("email", info.email)
                        put("photoUrl", info.photoUrl?.toString())
                    }
                )
            }
        }
        val payload = JSONObject().apply {
            put("error", exception.message ?: exception.javaClass.simpleName)
            put("operationType", operationType.name.lowercase())
            put("path", path)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", currentUser?.uid)
                    put("email", currentUser?.email)
                    put("emailVerified", currentUser?.isEmailVerified ?: false)
                    put("isAnonymous", currentUser?.isAnonymous ?: false)
                    put("providerInfo", providers)
                }
            )
        }
        val jsonError = payload.toString()
        Log.e(TAG, "FirestoreError: $jsonError", exception)
        throw IllegalStateException(jsonError, exception)
    }

    fun observeCloudProjects(): Flow<List<CloudProjectRecord>> = callbackFlow {
        val uid = authOrNull?.currentUser?.uid
        val db = firestoreOrNull
        if (uid.isNullOrBlank() || db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$uid/projects"
        val registration = db.collection(path)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        Log.e(TAG, "Permission denied observing $path", error)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(CloudProjectRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun backupProject(project: StudioProject): Result<CloudProjectRecord> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val safeDocId = sanitizeId(project.id)
        val path = "users/$uid/projects/$safeDocId"
        val docRef = db.document(path)
        val payloadJson = TimelinePayloadSerializer.encode(project).take(395_000)
        val safeTitle = project.title.trim().ifBlank { "Create Edit Project" }.take(120)
        val safeNotes = project.notes.trim().take(500)
        val effectsList = project.appliedEffectLabels.map { it.take(40) }.take(25)

        try {
            val existing = docRef.get().await()
            val commonFields = mutableMapOf<String, Any>(
                "title" to safeTitle,
                "notes" to safeNotes,
                "aspectRatioId" to project.aspectRatio.id.take(30),
                "totalDurationMs" to project.totalDurationMs.coerceIn(0L, 86_400_000L),
                "clipCount" to project.clips.size.coerceIn(0, 100),
                "audioVolume" to project.audioVolume.toDouble().coerceIn(0.0, 2.0),
                "audioStartOffsetMs" to project.audioStartOffsetMs.coerceIn(0L, 86_400_000L),
                "autoEnhanceExport" to project.autoEnhanceExport,
                "appliedEffects" to effectsList,
                "lastPlayheadMs" to project.lastPlayheadMs.coerceIn(0L, 86_400_000L),
                "timelinePayload" to payloadJson,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            project.audioTrackTitle?.takeIf { it.isNotBlank() }?.let {
                commonFields["audioTrackTitle"] = it.take(120)
            }
            project.selectedClipId?.takeIf { it.isNotBlank() }?.let {
                commonFields["selectedClipId"] = it.take(128)
            }

            if (existing.exists()) {
                docRef.update(commonFields).await()
            } else {
                commonFields["userId"] = uid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(commonFields).await()
            }
            CloudProjectRecord(
                id = safeDocId,
                userId = uid,
                title = safeTitle,
                notes = safeNotes,
                aspectRatioId = project.aspectRatio.id,
                totalDurationMs = project.totalDurationMs,
                clipCount = project.clips.size,
                audioTrackTitle = project.audioTrackTitle,
                audioVolume = project.audioVolume.toDouble(),
                audioStartOffsetMs = project.audioStartOffsetMs,
                autoEnhanceExport = project.autoEnhanceExport,
                appliedEffects = effectsList,
                lastPlayheadMs = project.lastPlayheadMs,
                selectedClipId = project.selectedClipId,
                timelinePayload = payloadJson
            )
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
        }
    }

    suspend fun deleteCloudProject(projectId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val safeDocId = sanitizeId(projectId)
        val path = "users/$uid/projects/$safeDocId"
        try {
            db.document(path).delete().await()
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
        }
    }

    fun observeSharedTemplates(): Flow<List<SharedTemplateRecord>> = callbackFlow {
        val db = firestoreOrNull
        if (authOrNull?.currentUser == null || db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "sharedTemplates"
        val registration = db.collection(path)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        Log.e(TAG, "Permission denied observing $path", error)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(SharedTemplateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun publishSharedTemplate(
        project: StudioProject,
        templateTitle: String,
        description: String,
        category: String
    ): Result<SharedTemplateRecord> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val authorName = (authOrNull?.currentUser?.displayName ?: "Create Edit Creator").trim().ifBlank { "Creator" }.take(80)
        val templateId = "tpl_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "sharedTemplates/$templateId"

        // Strip private local media URIs from the shared template so only reusable effects,
        // text styles, adjustment layers, stickers, and LUT grades are shared.
        val sanitizedTemplateProject = project.copy(
            clips = emptyList(),
            overlayClips = emptyList(),
            audioTrackUriString = null,
            extraAudioTracks = emptyList()
        )
        val payloadJson = TimelinePayloadSerializer.encode(sanitizedTemplateProject).take(395_000)
        val safeTitle = templateTitle.trim().ifBlank { project.title.ifBlank { "Pro Template" } }.take(100)
        val safeDesc = description.trim().take(300)
        val safeCategory = category.trim().ifBlank { "Reels" }.take(40)
        val effectsList = project.appliedEffectLabels.map { it.take(40) }.take(25)

        val data = mapOf(
            "authorId" to uid,
            "authorName" to authorName,
            "title" to safeTitle,
            "description" to safeDesc,
            "category" to safeCategory,
            "aspectRatioId" to project.aspectRatio.id.take(30),
            "durationMs" to project.totalDurationMs.coerceIn(0L, 86_400_000L),
            "appliedEffects" to effectsList,
            "templatePayload" to payloadJson,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.document(path).set(data).await()
            SharedTemplateRecord(
                id = templateId,
                authorId = uid,
                authorName = authorName,
                title = safeTitle,
                description = safeDesc,
                category = safeCategory,
                aspectRatioId = project.aspectRatio.id,
                durationMs = project.totalDurationMs,
                appliedEffects = effectsList,
                templatePayload = payloadJson
            )
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.CREATE, path)
        }
    }

    suspend fun deleteSharedTemplate(templateId: String): Result<Unit> = runCatching {
        requireUserId()
        val db = requireFirestore()
        val safeId = sanitizeId(templateId)
        val path = "sharedTemplates/$safeId"
        try {
            db.document(path).delete().await()
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
        }
    }

    // --- Creator Hub Ideas / Sticky Notes (Cloud-Synced) ---

    fun observeCreatorIdeas(): Flow<List<CreatorIdeaRecord>> = callbackFlow {
        val uid = authOrNull?.currentUser?.uid
        val db = firestoreOrNull
        if (uid.isNullOrBlank() || db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$uid/creatorIdeas"
        val registration = db.collection(path)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed observing $path", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(CreatorIdeaRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveCreatorIdea(
        ideaId: String? = null,
        title: String,
        body: String,
        platform: String,
        status: String,
        accentColorHex: Long
    ): Result<CreatorIdeaRecord> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val safeId = sanitizeId(ideaId ?: "idea_${UUID.randomUUID().toString().replace("-", "").take(16)}")
        val path = "users/$uid/creatorIdeas/$safeId"
        val docRef = db.document(path)
        val safeTitle = title.trim().ifBlank { "Untitled Video Idea" }.take(120)
        val safeBody = body.trim().take(1000)
        val safePlatform = platform.trim().ifBlank { "Reels" }.take(32)
        val safeStatus = status.trim().ifBlank { "Idea" }.take(24)

        try {
            val existing = docRef.get().await()
            val fields = mutableMapOf<String, Any>(
                "title" to safeTitle,
                "body" to safeBody,
                "platform" to safePlatform,
                "status" to safeStatus,
                "accentColorHex" to accentColorHex,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(fields).await()
            } else {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            CreatorIdeaRecord(
                id = safeId,
                userId = uid,
                title = safeTitle,
                body = safeBody,
                platform = safePlatform,
                status = safeStatus,
                accentColorHex = accentColorHex
            )
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
        }
    }

    suspend fun deleteCreatorIdea(ideaId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val safeId = sanitizeId(ideaId)
        val path = "users/$uid/creatorIdeas/$safeId"
        try {
            db.document(path).delete().await()
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
        }
    }

    // --- Cloud Brand Kit & Optional User-Owned Custom Handle Watermark (Default OFF, Zero App Watermark) ---

    fun observeDefaultBrandKit(): Flow<BrandKitRecord?> = callbackFlow {
        val uid = authOrNull?.currentUser?.uid
        val db = firestoreOrNull
        if (uid.isNullOrBlank() || db == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "users/$uid/brandKits/default"
        val registration = db.document(path)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed observing $path", error)
                    trySend(null)
                    return@addSnapshotListener
                }
                val record = snapshot?.takeIf { it.exists() }?.let { doc ->
                    runCatching {
                        doc.toObject(BrandKitRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }
                trySend(record)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveDefaultBrandKit(
        brandName: String,
        watermarkHandle: String,
        primaryColorHex: Long,
        accentColorHex: Long,
        cornerPosition: String,
        opacity: Double,
        scale: Double,
        watermarkEnabled: Boolean
    ): Result<BrandKitRecord> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val path = "users/$uid/brandKits/default"
        val docRef = db.document(path)
        val safeBrand = brandName.trim().ifBlank { "My Channel" }.take(80)
        val safeHandle = watermarkHandle.trim().take(60)
        val safeCorner = if (cornerPosition in listOf("TOP_LEFT", "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT")) {
            cornerPosition
        } else {
            "BOTTOM_RIGHT"
        }
        val safeOpacity = opacity.coerceIn(0.0, 1.0)
        val safeScale = scale.coerceIn(0.5, 2.0)

        try {
            val existing = docRef.get().await()
            val fields = mutableMapOf<String, Any>(
                "brandName" to safeBrand,
                "watermarkHandle" to safeHandle,
                "primaryColorHex" to primaryColorHex,
                "accentColorHex" to accentColorHex,
                "cornerPosition" to safeCorner,
                "opacity" to safeOpacity,
                "scale" to safeScale,
                "watermarkEnabled" to watermarkEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(fields).await()
            } else {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            BrandKitRecord(
                id = "default",
                userId = uid,
                brandName = safeBrand,
                watermarkHandle = safeHandle,
                primaryColorHex = primaryColorHex,
                accentColorHex = accentColorHex,
                cornerPosition = safeCorner,
                opacity = safeOpacity,
                scale = safeScale,
                watermarkEnabled = watermarkEnabled
            )
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
        }
    }

    // --- QR Code Shareable Cloud Presets / LUTs ---

    fun observeSharedPresets(): Flow<List<SharedPresetRecord>> = callbackFlow {
        val db = firestoreOrNull
        if (authOrNull?.currentUser == null || db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "sharedPresets"
        val registration = db.collection(path)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed observing $path", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(SharedPresetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun publishQrPreset(
        title: String,
        presetType: String,
        presetPayload: String
    ): Result<SharedPresetRecord> = runCatching {
        val uid = requireUserId()
        val db = requireFirestore()
        val authorName = (authOrNull?.currentUser?.displayName ?: "Creator").trim().ifBlank { "Creator" }.take(80)
        val presetId = "qr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "sharedPresets/$presetId"
        val safeTitle = title.trim().ifBlank { "Custom Studio Preset" }.take(100)
        val safeType = if (presetType in listOf("COLOR_LUT", "VFX_PACK", "GRAPH_CURVE", "BRAND_STYLE")) {
            presetType
        } else {
            "COLOR_LUT"
        }
        val safePayload = presetPayload.trim().ifBlank { "{}" }.take(59_000)

        val data = mapOf(
            "authorId" to uid,
            "authorName" to authorName,
            "title" to safeTitle,
            "presetType" to safeType,
            "presetPayload" to safePayload,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.document(path).set(data).await()
            SharedPresetRecord(
                id = presetId,
                authorId = uid,
                authorName = authorName,
                title = safeTitle,
                presetType = safeType,
                presetPayload = safePayload
            )
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.CREATE, path)
        }
    }

    suspend fun fetchQrPresetByCode(code: String): Result<SharedPresetRecord?> = runCatching {
        requireUserId()
        val db = requireFirestore()
        val safeId = sanitizeId(code.trim().removePrefix("CEQR:"))
        val path = "sharedPresets/$safeId"
        try {
            val snap = db.document(path).get().await()
            if (!snap.exists()) null
            else snap.toObject(SharedPresetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.copy(id = snap.id)
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, path)
        }
    }

    // --- Auto-Synced Live Trending Template Blueprints (Global Signed-In Feed) ---

    fun observeTrendingTemplates(): Flow<List<TrendingTemplateRecord>> = callbackFlow {
        val db = firestoreOrNull
        if (authOrNull?.currentUser == null || db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "trendingTemplates"
        val registration = db.collection(path)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        Log.e(TAG, "Permission denied observing $path", error)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(TrendingTemplateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun publishTrendingTemplatesBatch(
        templates: List<com.example.model.StarterProjectTemplate>,
        trendTopic: String
    ): Result<Int> {
        val uid = authOrNull?.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to publish live trending templates."))
        val db = firestoreOrNull
            ?: return Result.failure(IllegalStateException("Cloud database is not initialized yet."))
        if (templates.isEmpty()) return Result.success(0)

        val safeTopic = trendTopic.trim().take(80)
        val batch = db.batch()
        val chosen = templates.take(4)
        chosen.forEachIndexed { idx, tpl ->
            val docId = sanitizeId("auto_${uid.take(8)}_${System.currentTimeMillis()}_$idx")
            val docRef = db.document("trendingTemplates/$docId")
            val categoryStr = if (tpl.category.name in listOf("REELS", "YOUTUBE", "CINEMATIC", "PROMO", "VLOG")) {
                tpl.category.name
            } else "REELS"
            val ratioStr = if (tpl.aspectRatio.name in listOf("RATIO_9_16", "RATIO_16_9", "RATIO_1_1")) {
                tpl.aspectRatio.name
            } else "RATIO_9_16"
            val lutStr = tpl.colorGrading.lutPreset.name.ifBlank { "ANIME_VIBRANT" }.take(40)
            val effectStr = (tpl.effectClips.firstOrNull()?.type?.name ?: "TIME_ECHO_4D").take(40)
            val transStr = (tpl.scenes.firstOrNull()?.transitionOut?.preset?.name ?: "GLITCH_CUT").take(40)
            val h1 = (tpl.scenes.getOrNull(0)?.headline ?: "TRENDING NOW").trim().ifBlank { "TRENDING NOW" }.take(40)
            val h2 = (tpl.scenes.getOrNull(1)?.headline ?: "NEXT CLIP").trim().ifBlank { "NEXT CLIP" }.take(40)
            val hook = (tpl.textOverlays.firstOrNull()?.text ?: tpl.name.uppercase()).trim().ifBlank { "WAIT FOR IT" }.take(50)
            val safeTags = tpl.tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(10)

            val payload = mapOf(
                "authorId" to uid,
                "title" to tpl.name.trim().ifBlank { "Auto Trend ${idx + 1}" }.take(60),
                "category" to categoryStr,
                "tagline" to tpl.tagline.trim().take(180),
                "aspectRatio" to ratioStr,
                "audioTrackId" to tpl.audioTrackId.trim().ifBlank { "drift_phonk_808" }.take(50),
                "lutPreset" to lutStr,
                "effectType" to effectStr,
                "transitionPreset" to transStr,
                "popularityLabel" to tpl.popularityLabel.trim().ifBlank { "Auto Live" }.take(30),
                "trendTopic" to safeTopic,
                "headline1" to h1,
                "headline2" to h2,
                "captionHook" to hook,
                "tags" to safeTags,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(docRef, payload)
        }

        return try {
            batch.commit().await()
            Result.success(chosen.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                handleFirestoreError(e, FirestoreOperationType.WRITE, "trendingTemplates")
            } catch (logged: Exception) {
                Result.failure(logged)
            }
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "proj_${System.currentTimeMillis()}" }.take(120)

    companion object {
        private const val TAG = "CloudSyncRepository"
    }
}

@Keep
@IgnoreExtraProperties
data class CreatorIdeaRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val platform: String = "Reels",
    val status: String = "Idea",
    val accentColorHex: Long = 0xFF00E5FFL,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandKitRecord(
    @DocumentId val id: String = "default",
    val userId: String = "",
    val brandName: String = "",
    val watermarkHandle: String = "",
    val primaryColorHex: Long = 0xFF00E5FFL,
    val accentColorHex: Long = 0xFFA855F7L,
    val cornerPosition: String = "BOTTOM_RIGHT",
    val opacity: Double = 0.85,
    val scale: Double = 1.0,
    val watermarkEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedPresetRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val presetType: String = "COLOR_LUT",
    val presetPayload: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrendingTemplateRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val title: String = "",
    val category: String = "REELS",
    val tagline: String = "",
    val aspectRatio: String = "RATIO_9_16",
    val audioTrackId: String = "drift_phonk_808",
    val lutPreset: String = "ANIME_VIBRANT",
    val effectType: String = "TIME_ECHO_4D",
    val transitionPreset: String = "GLITCH_CUT",
    val popularityLabel: String = "Auto Live",
    val trendTopic: String = "",
    val headline1: String = "TRENDING NOW",
    val headline2: String = "NEXT CLIP",
    val captionHook: String = "WAIT FOR IT",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
