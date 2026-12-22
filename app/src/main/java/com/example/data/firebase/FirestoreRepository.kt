package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.CustomApiSource
import com.example.data.model.AlertLogRecord
import com.example.data.model.CustomApiRecord
import com.example.data.model.FeedbackReportRecord
import com.example.data.model.SavedItemRecord
import com.example.data.model.SearchHistoryRecord
import com.example.data.model.UserPreferencesRecord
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

class FirestoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    @Volatile
    private var verifiedAdminUid: String? = null

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to use cloud sync.")

    fun isCurrentUserAdmin(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return verifiedAdminUid == uid
    }

    suspend fun refreshAdminStatus(uid: String?): Boolean {
        if (uid.isNullOrBlank() || auth.currentUser?.uid != uid) {
            verifiedAdminUid = null
            return false
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            val isAdmin = snap.exists()
            verifiedAdminUid = if (isAdmin) uid else null
            isAdmin
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            verifiedAdminUid = null
            false
        }
    }

    fun observeSavedItems(uid: String): Flow<List<SavedItemRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "users/$uid/saved_items"
        emitAll(
            db.collection("users").document(uid).collection("saved_items")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SavedItemRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveItem(
        itemType: String,
        title: String,
        subtitle: String,
        source: String,
        platform: String,
        country: String,
        url: String,
        content: String,
        dataFreshness: String,
        verifiedSource: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_items"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(300)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty." }
            val safeId = sanitizeDocId("${itemType}_${cleanTitle.hashCode()}")
            val ref = db.collection("users").document(uid).collection("saved_items").document(safeId)
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "itemType" to itemType.take(20),
                "title" to cleanTitle,
                "subtitle" to subtitle.take(500),
                "source" to source.take(120),
                "platform" to platform.take(80),
                "country" to country.take(16),
                "url" to url.take(1000),
                "content" to content.take(8000),
                "dataFreshness" to dataFreshness.take(80),
                "verifiedSource" to verifiedSource,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID must not be blank." }
            val ref = db.collection("users").document(uid).collection("saved_items").document(itemId)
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

    fun observeSearchHistory(uid: String): Flow<List<SearchHistoryRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "users/$uid/search_history"
        emitAll(
            db.collection("users").document(uid).collection("search_history")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SearchHistoryRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addSearchHistory(query: String, category: String = "ALL"): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/search_history"
        return try {
            val uid = requireUserId()
            val clean = query.trim().take(200)
            require(clean.isNotEmpty()) { "Query cannot be empty." }
            val docId = sanitizeDocId("q_${clean.lowercase().hashCode()}")
            val ref = db.collection("users").document(uid).collection("search_history").document(docId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "query" to clean,
                        "category" to category.take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "query" to clean,
                        "category" to category.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistoryItem(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/search_history/$entryId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("search_history").document(entryId)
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

    suspend fun savePreferences(prefs: UserPreferencesRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/preferences"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("settings").document("preferences")
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "themeMode" to prefs.themeMode,
                "selectedCountry" to prefs.selectedCountry.take(10),
                "compareCountry" to prefs.compareCountry.take(10),
                "notifyViral" to prefs.notifyViral,
                "notifyBreaking" to prefs.notifyBreaking,
                "notifyRegional" to prefs.notifyRegional,
                "notifyPersonalities" to prefs.notifyPersonalities,
                "notifySaved" to prefs.notifySaved,
                "notifyBriefing" to prefs.notifyBriefing,
                "briefingHour" to prefs.briefingHour.coerceIn(0, 23),
                "briefingMinute" to prefs.briefingMinute.coerceIn(0, 59),
                "quietStartHour" to prefs.quietStartHour.coerceIn(0, 23),
                "quietEndHour" to prefs.quietEndHour.coerceIn(0, 23),
                "frequency" to prefs.frequency,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadPreferences(uid: String): UserPreferencesRecord? {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return null
        val path = "users/$uid/settings/preferences"
        return try {
            val snap = db.collection("users").document(uid).collection("settings").document("preferences").get().await()
            if (snap.exists()) {
                snap.toObject(UserPreferencesRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    fun observeAlerts(uid: String): Flow<List<AlertLogRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AlertLogRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun logRealAlert(
        notifType: String,
        title: String,
        body: String,
        source: String,
        country: String,
        url: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId("al_${System.currentTimeMillis()}")
            val ref = db.collection("users").document(uid).collection("notifications").document(docId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "notifType" to notifType,
                    "title" to title.trim().take(250),
                    "body" to body.take(1000),
                    "source" to source.take(120),
                    "country" to country.take(16),
                    "url" to url.take(1000),
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAlertRead(notifId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notifId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "readFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitFeedback(
        reportType: String,
        subject: String,
        message: String,
        appVersion: String
    ): Result<Unit> {
        var docPath = "feedback_reports"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().take(160)
            val cleanMessage = message.trim().take(3000)
            require(cleanSubject.isNotEmpty() && cleanMessage.isNotEmpty()) {
                "Subject and message are required."
            }
            val docId = sanitizeDocId("fb_${System.currentTimeMillis()}")
            val ref = db.collection("feedback_reports").document(docId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reportType" to reportType,
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "appVersion" to appVersion.take(32),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeFeedbackReportsForAdmin(uid: String): Flow<List<FeedbackReportRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid || !isCurrentUserAdmin()) return@flow
        val path = "feedback_reports"
        emitAll(
            db.collection("feedback_reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FeedbackReportRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun updateFeedbackStatus(reportId: String, newStatus: String): Result<Unit> {
        var docPath = "feedback_reports/$reportId"
        return try {
            requireUserId()
            require(isCurrentUserAdmin()) { "Admin access required." }
            val ref = db.collection("feedback_reports").document(reportId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeCustomApis(uid: String): Flow<List<CustomApiRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "users/$uid/custom_apis"
        emitAll(
            db.collection("users").document(uid).collection("custom_apis")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CustomApiRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertCustomApi(source: CustomApiSource): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_apis/${source.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(source.id)
            val cleanUrl = source.url.trim().take(1000)
            require(cleanUrl.startsWith("https://")) { "Feed link must start with https://" }
            val ref = db.collection("users").document(uid).collection("custom_apis").document(safeId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "name" to source.name.trim().take(100),
                        "url" to cleanUrl,
                        "format" to source.format.name,
                        "authHeaderName" to source.authHeaderName.trim().take(80),
                        "authHeaderPrefix" to source.authHeaderPrefix.take(40),
                        "requiresKey" to source.requiresKey,
                        "enabled" to source.enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to source.name.trim().take(100),
                        "url" to cleanUrl,
                        "format" to source.format.name,
                        "authHeaderName" to source.authHeaderName.trim().take(80),
                        "authHeaderPrefix" to source.authHeaderPrefix.take(40),
                        "requiresKey" to source.requiresKey,
                        "enabled" to source.enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomApi(apiId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_apis/$apiId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(apiId)
            val ref = db.collection("users").document(uid).collection("custom_apis").document(safeId)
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

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifEmpty { "doc_${System.currentTimeMillis()}" }
}
