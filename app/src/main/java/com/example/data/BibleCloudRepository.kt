package com.example.data

import android.content.Context
import com.example.R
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BibleCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your BIBLE AI data.")

    fun currentEmail(): String? = auth.currentUser?.email

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.guardFirestoreErrors(
        uid: String,
        op: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val ex = fsError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }

    // --- USER PROFILE ---
    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Believer" }.take(80)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "preferredLanguage" to "en",
                        "preferredTranslation" to "KJV",
                        "readerFontSize" to 18,
                        "darkReaderMode" to true,
                        "remindersEnabled" to true,
                        "streakCount" to 1,
                        "totalChaptersRead" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        preferredLanguage: String? = null,
        preferredTranslation: String? = null,
        readerFontSize: Int? = null,
        darkReaderMode: Boolean? = null,
        remindersEnabled: Boolean? = null,
        incrementChaptersRead: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let { updates["preferredLanguage"] = it }
            preferredTranslation?.let { updates["preferredTranslation"] = it }
            readerFontSize?.let { updates["readerFontSize"] = it.coerceIn(14, 30) }
            darkReaderMode?.let { updates["darkReaderMode"] = it }
            remindersEnabled?.let { updates["remindersEnabled"] = it }
            if (incrementChaptersRead) {
                updates["totalChaptersRead"] = FieldValue.increment(1L)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- BOOKMARKS ---
    fun observeBookmarks(): Flow<List<BookmarkDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(BookmarkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun toggleBookmark(
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        translationCode: String,
        versePreview: String,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "${bookId}_${chapter}_${verse}_${translationCode}"
        val path = "users/$uid/bookmarks/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("bookmarks").document(docId)
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "bookId" to bookId.take(40),
                        "bookName" to bookName.take(60),
                        "chapter" to chapter.coerceIn(1, 150),
                        "verse" to verse.coerceIn(1, 176),
                        "translationCode" to translationCode.take(20),
                        "versePreview" to versePreview.take(600),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- HIGHLIGHTS ---
    fun observeHighlights(): Flow<List<HighlightDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/highlights"
        emitAll(
            db.collection("users").document(uid).collection("highlights")
                .snapshots()
                .map { it.toObjects(HighlightDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun setHighlight(
        bookId: String,
        chapter: Int,
        verse: Int,
        colorKey: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "${bookId}_${chapter}_${verse}"
        val path = "users/$uid/highlights/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("highlights").document(docId)
            if (colorKey == null) {
                ref.delete().await()
            } else {
                val safeColor = colorKey.takeIf { it in setOf("gold", "emerald", "sapphire", "amber", "rose") } ?: "gold"
                val snap = ref.get().await()
                if (snap.exists()) {
                    ref.update(mapOf("colorHex" to safeColor, "updatedAt" to FieldValue.serverTimestamp())).await()
                } else {
                    ref.set(
                        mapOf(
                            "userId" to uid,
                            "bookId" to bookId.take(40),
                            "chapter" to chapter.coerceIn(1, 150),
                            "verse" to verse.coerceIn(1, 176),
                            "colorHex" to safeColor,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PERSONAL NOTES ---
    fun observeNotes(): Flow<List<NoteDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(NoteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveNote(
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        content: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val trimmed = content.trim().take(2000)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Note cannot be empty."))
        val docId = "${bookId}_${chapter}_${verse}"
        val path = "users/$uid/notes/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("notes").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(mapOf("content" to trimmed, "updatedAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "bookId" to bookId.take(40),
                        "bookName" to bookName.take(60),
                        "chapter" to chapter.coerceIn(1, 150),
                        "verse" to verse.coerceIn(1, 176),
                        "content" to trimmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/notes/$noteId"
        return try {
            db.collection("users").document(uid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- READING HISTORY & PLAN PROGRESS ---
    fun observeReadingHistory(): Flow<List<ReadingHistoryDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reading_history"
        emitAll(
            db.collection("users").document(uid).collection("reading_history")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { it.toObjects(ReadingHistoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun recordReadingHistory(
        bookId: String,
        bookName: String,
        chapter: Int,
        translationCode: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "${bookId}_${chapter}"
        val path = "users/$uid/reading_history/$docId"
        return try {
            db.collection("users").document(uid).collection("reading_history").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "bookId" to bookId.take(40),
                        "bookName" to bookName.take(60),
                        "chapter" to chapter.coerceIn(1, 150),
                        "translationCode" to translationCode.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePlanProgress(): Flow<List<PlanProgressDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/plan_progress"
        emitAll(
            db.collection("users").document(uid).collection("plan_progress")
                .snapshots()
                .map { it.toObjects(PlanProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun advancePlanProgress(planId: String, completedDays: Int, totalDays: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val clamped = completedDays.coerceIn(0, totalDays)
        val status = if (clamped >= totalDays) "completed" else "active"
        val path = "users/$uid/plan_progress/$planId"
        return try {
            db.collection("users").document(uid).collection("plan_progress").document(planId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "planId" to planId.take(60),
                        "completedDays" to clamped,
                        "totalDays" to totalDays.coerceIn(1, 366),
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- AUTO-GENERATED CUSTOM READING PLANS ---
    fun observeCustomPlans(): Flow<List<CustomPlanDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/custom_plans"
        emitAll(
            db.collection("users").document(uid).collection("custom_plans")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CustomPlanDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createCustomPlan(
        title: String,
        theme: String,
        languageCode: String,
        dailyItems: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeItems = dailyItems.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(366)
        if (safeItems.isEmpty()) return Result.failure(IllegalArgumentException("Plan must contain at least 1 daily reading."))
        val safeLang = if (languageCode in LanguageCatalog.supportedCodes) languageCode else "en"
        val docRef = db.collection("users").document(uid).collection("custom_plans").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "$theme Plan (${safeItems.size} Days)" }.take(120),
                    "theme" to theme.trim().ifBlank { "Scripture" }.take(80),
                    "languageCode" to safeLang,
                    "totalDays" to safeItems.size,
                    "completedDays" to 0,
                    "dailyItems" to safeItems,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun advanceCustomPlan(planId: String, completedDays: Int, totalDays: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val clamped = completedDays.coerceIn(0, totalDays)
        val status = if (clamped >= totalDays) "completed" else "active"
        val path = "users/$uid/custom_plans/$planId"
        return try {
            db.collection("users").document(uid).collection("custom_plans").document(planId)
                .update(
                    mapOf(
                        "completedDays" to clamped,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomPlan(planId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/custom_plans/$planId"
        return try {
            db.collection("users").document(uid).collection("custom_plans").document(planId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PRIVATE PRAYER JOURNAL ---
    fun observePrayers(): Flow<List<PrayerEntryDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/prayers"
        emitAll(
            db.collection("users").document(uid).collection("prayers")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(PrayerEntryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createPrayer(
        title: String,
        details: String,
        category: String,
        privateNote: String,
        shareToCommunity: Boolean,
        authorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeTitle = title.trim().take(120)
        if (safeTitle.isEmpty()) return Result.failure(IllegalArgumentException("Prayer title is required."))
        val safeCat = category.takeIf { it in setOf("Praise", "Guidance", "Healing", "Family", "Intercession", "Personal") } ?: "Personal"
        val docRef = db.collection("users").document(uid).collection("prayers").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to safeTitle,
                "details" to details.trim().take(2000),
                "category" to safeCat,
                "status" to "active",
                "sharedToCommunity" to shareToCommunity,
                "privateNote" to privateNote.trim().take(1000).takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            if (shareToCommunity) {
                createCommunityPost(
                    authorName = authorName,
                    postType = "prayer",
                    body = "$safeTitle — ${details.trim()}".take(1500),
                    verseRef = ""
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePrayerStatus(prayerId: String, markAnswered: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/prayers/$prayerId"
        return try {
            db.collection("users").document(uid).collection("prayers").document(prayerId)
                .update(
                    mapOf(
                        "status" to if (markAnswered) "answered" else "active",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrayer(prayerId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/prayers/$prayerId"
        return try {
            db.collection("users").document(uid).collection("prayers").document(prayerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SAVED DEVOTIONALS ---
    fun observeSavedDevotionals(): Flow<List<SavedDevotionalDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/saved_devotionals"
        emitAll(
            db.collection("users").document(uid).collection("saved_devotionals")
                .snapshots()
                .map { it.toObjects(SavedDevotionalDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun toggleSavedDevotional(
        devotionalId: String,
        title: String,
        verseRef: String,
        currentlySaved: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/saved_devotionals/$devotionalId"
        return try {
            val ref = db.collection("users").document(uid).collection("saved_devotionals").document(devotionalId)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "devotionalId" to devotionalId.take(60),
                        "title" to title.take(140),
                        "verseRef" to verseRef.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- QUIZ ATTEMPTS ---
    fun observeQuizAttempts(): Flow<List<QuizAttemptDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/quiz_attempts"
        emitAll(
            db.collection("users").document(uid).collection("quiz_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(QuizAttemptDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun recordQuizAttempt(
        quizId: String,
        quizTitle: String,
        sourceType: String,
        score: Int,
        totalQuestions: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeTotal = totalQuestions.coerceIn(1, 10000)
        val safeScore = score.coerceIn(0, safeTotal)
        val safeSource = if (sourceType == "ai_generated") "ai_generated" else "verified"
        val ref = db.collection("users").document(uid).collection("quiz_attempts").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "quizId" to quizId.take(80),
                    "quizTitle" to quizTitle.take(140),
                    "sourceType" to safeSource,
                    "score" to safeScore,
                    "totalQuestions" to safeTotal,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- MEDIA FAVORITES & HISTORY ---
    fun observeMediaHistory(): Flow<List<MediaHistoryDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/media_history"
        emitAll(
            db.collection("users").document(uid).collection("media_history")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(MediaHistoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun upsertMediaHistory(
        mediaId: String,
        mediaType: String,
        title: String,
        favorite: Boolean,
        progressPercent: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeType = mediaType.takeIf { it in setOf("audio", "video", "worship", "sermon") } ?: "audio"
        val path = "users/$uid/media_history/$mediaId"
        return try {
            db.collection("users").document(uid).collection("media_history").document(mediaId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "mediaId" to mediaId.take(80),
                        "mediaType" to safeType,
                        "title" to title.take(140),
                        "favorite" to favorite,
                        "progressPercent" to progressPercent.coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- AI USAGE TRACKING ---
    fun observeTodayAiUsageCount(): Flow<Int> = flow {
        val uid = requireUserId()
        val today = todayKey()
        val path = "users/$uid/ai_usage"
        emitAll(
            db.collection("users").document(uid).collection("ai_usage")
                .whereEqualTo("dayKey", today)
                .snapshots()
                .map { it.size() }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun logAiUsage(
        provider: String,
        language: String,
        promptChars: Int,
        requestType: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = db.collection("users").document(uid).collection("ai_usage").document()
        val safeLang = language.takeIf { it in LanguageCatalog.supportedCodes } ?: "en"
        val safeType = requestType.takeIf { it in setOf("study", "quiz", "summary", "explain", "storyboard", "translate", "plan", "devotional") } ?: "study"
        val safeProvider = if (provider == "openai_adapter") "openai_adapter" else "gemini_firebase_ai"
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "dayKey" to todayKey(),
                    "provider" to safeProvider,
                    "language" to safeLang,
                    "promptChars" to promptChars.coerceIn(1, 8000),
                    "requestType" to safeType,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- COMMUNITY ---
    fun observeCommunityPosts(): Flow<List<CommunityPostDoc>> = flow {
        val uid = requireUserId()
        val path = "community_posts"
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(CommunityPostDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createCommunityPost(
        authorName: String,
        postType: String,
        body: String,
        verseRef: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val trimmedBody = body.trim().take(1500)
        if (trimmedBody.isEmpty()) return Result.failure(IllegalArgumentException("Post text cannot be empty."))
        val safeType = postType.takeIf { it in setOf("prayer", "reflection", "testimony") } ?: "prayer"
        val ref = db.collection("community_posts").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Believer" }.take(80),
                "postType" to safeType,
                "body" to trimmedBody,
                "verseRef" to verseRef.trim().take(80).takeIf { it.isNotEmpty() },
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun incrementPostLike(postId: String): Result<Unit> {
        requireUserId()
        val path = "community_posts/$postId"
        return try {
            db.collection("community_posts").document(postId)
                .update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, authorName: String, body: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val trimmed = body.trim().take(600)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        val postRef = db.collection("community_posts").document(postId)
        val commentRef = postRef.collection("comments").document()
        return try {
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Believer" }.take(80),
                    "body" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, commentRef.path)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<CommunityCommentDoc>> = flow {
        val uid = requireUserId()
        val path = "community_posts/$postId/comments"
        emitAll(
            db.collection("community_posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(CommunityCommentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun reportPost(postId: String, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeReason = reason.trim().take(500)
        if (safeReason.length < 3) return Result.failure(IllegalArgumentException("Please provide a brief reason."))
        val ref = db.collection("community_reports").document()
        return try {
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetPostId" to postId.take(128),
                    "reason" to safeReason,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- ADMIN ---
    fun observeReportsAdmin(): Flow<List<CommunityReportDoc>> = flow {
        val uid = requireUserId()
        val path = "community_reports"
        emitAll(
            db.collection("community_reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CommunityReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun moderatePostStatus(postId: String, hidePost: Boolean): Result<Unit> {
        requireUserId()
        val path = "community_posts/$postId"
        return try {
            db.collection("community_posts").document(postId)
                .update(
                    mapOf(
                        "status" to if (hidePost) "hidden" else "active",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        requireUserId()
        val safeStatus = if (status == "dismissed") "dismissed" else "reviewed"
        val path = "community_reports/$reportId"
        return try {
            db.collection("community_reports").document(reportId)
                .update(mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAppSettings(): Flow<AppSettingDoc?> = flow {
        val uid = requireUserId()
        val path = "app_settings/global"
        emitAll(
            db.collection("app_settings").document("global").snapshots()
                .map { it.toObject(AppSettingDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveAppSettings(dailyAiLimit: Int, defaultAiProvider: String, communityEnabled: Boolean, maintenanceMessage: String): Result<Unit> {
        requireUserId()
        val path = "app_settings/global"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "dailyAiLimit" to dailyAiLimit.coerceIn(1, 200),
                "defaultAiProvider" to if (defaultAiProvider == "openai_adapter") "openai_adapter" else "gemini_firebase_ai",
                "communityEnabled" to communityEnabled,
                "maintenanceMessage" to maintenanceMessage.trim().take(300).takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("app_settings").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTranslationLicense(
        code: String,
        name: String,
        languageCode: String,
        publisher: String,
        copyrightOwner: String,
        licenseStatus: String,
        availabilityStatus: String
    ): Result<Unit> {
        requireUserId()
        val docId = code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_\\-]"), "_").take(20)
        val path = "translations/$docId"
        return try {
            db.collection("translations").document(docId).set(
                mapOf(
                    "code" to docId,
                    "name" to name.trim().take(100),
                    "languageCode" to languageCode.trim().lowercase(Locale.US).take(10),
                    "publisher" to publisher.trim().take(120),
                    "copyrightOwner" to copyrightOwner.trim().take(120),
                    "licenseStatus" to licenseStatus,
                    "availabilityStatus" to availabilityStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountData(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
