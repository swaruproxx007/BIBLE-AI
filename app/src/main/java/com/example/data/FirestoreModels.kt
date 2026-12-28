package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "karanam.paulaugustine2008@gmail.com"
const val MINISTRY_PRAYER_EMAIL = "karanam.paulaugustine2008@gmail.com"
const val WHATSAPP_GROUP_URL = "https://chat.whatsapp.com/GBBTzQ2Y9GuJ7mPCtoiM0x?s=cl&p=a&iam=2"
const val DEFAULT_DAILY_AI_LIMIT = 25

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Believer",
    val preferredLanguage: String = "en",
    val preferredTranslation: String = "KJV",
    val readerFontSize: Int = 18,
    val darkReaderMode: Boolean = true,
    val remindersEnabled: Boolean = true,
    val streakCount: Int = 1,
    val totalChaptersRead: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookName: String = "",
    val chapter: Int = 1,
    val verse: Int = 1,
    val translationCode: String = "KJV",
    val versePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HighlightDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val chapter: Int = 1,
    val verse: Int = 1,
    val colorHex: String = "gold",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookName: String = "",
    val chapter: Int = 1,
    val verse: Int = 1,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReadingHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookName: String = "",
    val chapter: Int = 1,
    val translationCode: String = "KJV",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlanProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val completedDays: Int = 0,
    val totalDays: Int = 7,
    val status: String = "active",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomPlanDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val theme: String = "Peace",
    val languageCode: String = "en",
    val totalDays: Int = 7,
    val completedDays: Int = 0,
    val dailyItems: List<String> = emptyList(),
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrayerEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val details: String = "",
    val category: String = "Personal",
    val status: String = "active",
    val sharedToCommunity: Boolean = false,
    val privateNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedDevotionalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val devotionalId: String = "",
    val title: String = "",
    val verseRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttemptDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val sourceType: String = "verified",
    val score: Int = 0,
    val totalQuestions: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val mediaType: String = "audio",
    val title: String = "",
    val favorite: Boolean = false,
    val progressPercent: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiUsageLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayKey: String = "",
    val provider: String = "gemini_firebase_ai",
    val language: String = "en",
    val promptChars: Int = 0,
    val requestType: String = "study",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPostDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val postType: String = "prayer",
    val body: String = "",
    val verseRef: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityCommentDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityReportDoc(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetPostId: String = "",
    val reason: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TranslationOverrideDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val languageCode: String = "en",
    val publisher: String = "",
    val copyrightOwner: String = "",
    val licenseStatus: String = "pending_permission",
    val availabilityStatus: String = "awaiting_import",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettingDoc(
    @DocumentId val id: String = "",
    val dailyAiLimit: Int = DEFAULT_DAILY_AI_LIMIT,
    val defaultAiProvider: String = "gemini_firebase_ai",
    val communityEnabled: Boolean = true,
    val maintenanceMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Success<T>(val data: T) : UiLoadState<T>
    data class Error(val message: String) : UiLoadState<Nothing>
}
