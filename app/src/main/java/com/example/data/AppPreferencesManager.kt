package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bibleAiDataStore: DataStore<Preferences> by preferencesDataStore(name = "bible_ai_prefs")

data class LastAudioPrefs(
    val bookId: String = "PSA",
    val bookName: String = "Psalms",
    val chapter: Int = 23,
    val verseIndex: Int = 0,
    val primaryLangCode: String = "en",
    val subLangCode: String = "none",
    val speakSubLang: Boolean = false,
    val speed: Float = 1.0f
)

data class LastReaderPrefs(
    val bookId: String = "PSA",
    val bookName: String = "Psalms",
    val chapter: Int = 23,
    val translationCode: String = "KJV"
)

data class NotificationPrefs(
    val dailyVerseEnabled: Boolean = true,
    val readingPlanEnabled: Boolean = true,
    val videoClassesEnabled: Boolean = true,
    val communityUpdatesEnabled: Boolean = true
)

data class StudyPrefs(
    val autoSyncStudyOnline: Boolean = true,
    val defaultBookmarkFolder: String = "General",
    val lastReaderScrollIndex: Int = 0
)

class AppPreferencesManager(context: Context) {
    private val dataStore = context.applicationContext.bibleAiDataStore

    private object Keys {
        val AUDIO_BOOK_ID = stringPreferencesKey("audio_book_id")
        val AUDIO_BOOK_NAME = stringPreferencesKey("audio_book_name")
        val AUDIO_CHAPTER = intPreferencesKey("audio_chapter")
        val AUDIO_VERSE_INDEX = intPreferencesKey("audio_verse_index")
        val AUDIO_PRIMARY_LANG = stringPreferencesKey("audio_primary_lang")
        val AUDIO_SUB_LANG = stringPreferencesKey("audio_sub_lang")
        val AUDIO_SPEAK_SUB = booleanPreferencesKey("audio_speak_sub")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")

        val READER_BOOK_ID = stringPreferencesKey("reader_book_id")
        val READER_BOOK_NAME = stringPreferencesKey("reader_book_name")
        val READER_CHAPTER = intPreferencesKey("reader_chapter")
        val READER_TRANSLATION = stringPreferencesKey("reader_translation")

        val NOTIF_DAILY_VERSE = booleanPreferencesKey("notif_daily_verse")
        val NOTIF_READING_PLAN = booleanPreferencesKey("notif_reading_plan")
        val NOTIF_VIDEO_CLASSES = booleanPreferencesKey("notif_video_classes")
        val NOTIF_COMMUNITY = booleanPreferencesKey("notif_community")

        val STUDY_AUTO_SYNC = booleanPreferencesKey("study_auto_sync_online")
        val STUDY_DEFAULT_FOLDER = stringPreferencesKey("study_default_bookmark_folder")
        val READER_SCROLL_INDEX = intPreferencesKey("reader_last_scroll_index")
    }

    val lastAudioPrefs: Flow<LastAudioPrefs> = dataStore.data.map { prefs ->
        LastAudioPrefs(
            bookId = prefs[Keys.AUDIO_BOOK_ID] ?: "PSA",
            bookName = prefs[Keys.AUDIO_BOOK_NAME] ?: "Psalms",
            chapter = prefs[Keys.AUDIO_CHAPTER] ?: 23,
            verseIndex = prefs[Keys.AUDIO_VERSE_INDEX] ?: 0,
            primaryLangCode = prefs[Keys.AUDIO_PRIMARY_LANG] ?: "en",
            subLangCode = prefs[Keys.AUDIO_SUB_LANG] ?: "none",
            speakSubLang = prefs[Keys.AUDIO_SPEAK_SUB] ?: false,
            speed = prefs[Keys.AUDIO_SPEED] ?: 1.0f
        )
    }

    val lastReaderPrefs: Flow<LastReaderPrefs> = dataStore.data.map { prefs ->
        LastReaderPrefs(
            bookId = prefs[Keys.READER_BOOK_ID] ?: "PSA",
            bookName = prefs[Keys.READER_BOOK_NAME] ?: "Psalms",
            chapter = prefs[Keys.READER_CHAPTER] ?: 23,
            translationCode = prefs[Keys.READER_TRANSLATION] ?: "KJV"
        )
    }

    val notificationPrefs: Flow<NotificationPrefs> = dataStore.data.map { prefs ->
        NotificationPrefs(
            dailyVerseEnabled = prefs[Keys.NOTIF_DAILY_VERSE] ?: true,
            readingPlanEnabled = prefs[Keys.NOTIF_READING_PLAN] ?: true,
            videoClassesEnabled = prefs[Keys.NOTIF_VIDEO_CLASSES] ?: true,
            communityUpdatesEnabled = prefs[Keys.NOTIF_COMMUNITY] ?: true
        )
    }

    val studyPrefs: Flow<StudyPrefs> = dataStore.data.map { prefs ->
        StudyPrefs(
            autoSyncStudyOnline = prefs[Keys.STUDY_AUTO_SYNC] ?: true,
            defaultBookmarkFolder = prefs[Keys.STUDY_DEFAULT_FOLDER] ?: "General",
            lastReaderScrollIndex = prefs[Keys.READER_SCROLL_INDEX] ?: 0
        )
    }

    suspend fun saveLastAudioState(
        bookId: String? = null,
        bookName: String? = null,
        chapter: Int? = null,
        verseIndex: Int? = null,
        primaryLangCode: String? = null,
        subLangCode: String? = null,
        speakSubLang: Boolean? = null,
        speed: Float? = null
    ) {
        dataStore.edit { prefs ->
            bookId?.let { prefs[Keys.AUDIO_BOOK_ID] = it }
            bookName?.let { prefs[Keys.AUDIO_BOOK_NAME] = it }
            chapter?.let { prefs[Keys.AUDIO_CHAPTER] = it.coerceAtLeast(1) }
            verseIndex?.let { prefs[Keys.AUDIO_VERSE_INDEX] = it.coerceAtLeast(0) }
            primaryLangCode?.let { prefs[Keys.AUDIO_PRIMARY_LANG] = it }
            subLangCode?.let { prefs[Keys.AUDIO_SUB_LANG] = it }
            speakSubLang?.let { prefs[Keys.AUDIO_SPEAK_SUB] = it }
            speed?.let { prefs[Keys.AUDIO_SPEED] = it.coerceIn(0.75f, 1.5f) }
        }
    }

    suspend fun saveLastReaderState(
        bookId: String,
        bookName: String,
        chapter: Int,
        translationCode: String
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.READER_BOOK_ID] = bookId
            prefs[Keys.READER_BOOK_NAME] = bookName
            prefs[Keys.READER_CHAPTER] = chapter.coerceAtLeast(1)
            prefs[Keys.READER_TRANSLATION] = translationCode
        }
    }

    suspend fun saveNotificationPrefs(prefsValue: NotificationPrefs) {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIF_DAILY_VERSE] = prefsValue.dailyVerseEnabled
            prefs[Keys.NOTIF_READING_PLAN] = prefsValue.readingPlanEnabled
            prefs[Keys.NOTIF_VIDEO_CLASSES] = prefsValue.videoClassesEnabled
            prefs[Keys.NOTIF_COMMUNITY] = prefsValue.communityUpdatesEnabled
        }
    }

    suspend fun saveStudyPrefs(
        autoSyncStudyOnline: Boolean? = null,
        defaultBookmarkFolder: String? = null,
        lastReaderScrollIndex: Int? = null
    ) {
        dataStore.edit { prefs ->
            autoSyncStudyOnline?.let { prefs[Keys.STUDY_AUTO_SYNC] = it }
            defaultBookmarkFolder?.let { prefs[Keys.STUDY_DEFAULT_FOLDER] = it }
            lastReaderScrollIndex?.let { prefs[Keys.READER_SCROLL_INDEX] = it.coerceAtLeast(0) }
        }
    }
}
