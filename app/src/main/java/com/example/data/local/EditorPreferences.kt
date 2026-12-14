package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.editorDataStore: DataStore<Preferences> by preferencesDataStore(name = "nevta_editor_prefs")

class EditorPreferences(private val context: Context) {

    private object Keys {
        val EDITOR_NAME = stringPreferencesKey("editor_name")
        val FAMILY_TITLE = stringPreferencesKey("family_title")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_DRIVE_FILE_ID = stringPreferencesKey("active_drive_file_id")
        val ACTIVE_DIARY_NAME = stringPreferencesKey("active_diary_name")
        val IS_DIARY_HOST = booleanPreferencesKey("is_diary_host")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val PENDING_JOIN_FILE_ID = stringPreferencesKey("pending_join_file_id")
    }

    val editorNameFlow: Flow<String?> = context.editorDataStore.data.map { prefs ->
        val stored = prefs[Keys.EDITOR_NAME]?.trim()
        if (stored.isNullOrEmpty()) null else stored
    }

    val familyTitleFlow: Flow<String> = context.editorDataStore.data.map { prefs ->
        prefs[Keys.FAMILY_TITLE]?.trim().orEmpty()
    }

    val languageFlow: Flow<AppLanguage> = context.editorDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
    }

    val activeDriveFileIdFlow: Flow<String> = context.editorDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_DRIVE_FILE_ID]?.trim().orEmpty()
    }

    val activeDiaryNameFlow: Flow<String> = context.editorDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_DIARY_NAME]?.trim().orEmpty()
    }

    val isDiaryHostFlow: Flow<Boolean> = context.editorDataStore.data.map { prefs ->
        prefs[Keys.IS_DIARY_HOST] ?: false
    }

    val lastSyncedAtFlow: Flow<Long> = context.editorDataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNCED_AT] ?: 0L
    }

    val pendingJoinFileIdFlow: Flow<String> = context.editorDataStore.data.map { prefs ->
        prefs[Keys.PENDING_JOIN_FILE_ID]?.trim().orEmpty()
    }

    suspend fun saveEditorName(name: String) {
        val cleaned = name.trim()
        if (cleaned.isNotEmpty()) {
            context.editorDataStore.edit { prefs ->
                prefs[Keys.EDITOR_NAME] = cleaned
            }
        }
    }

    suspend fun saveFamilyTitle(title: String) {
        val cleaned = title.trim()
        context.editorDataStore.edit { prefs ->
            if (cleaned.isEmpty()) {
                prefs.remove(Keys.FAMILY_TITLE)
            } else {
                prefs[Keys.FAMILY_TITLE] = cleaned
            }
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.editorDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun saveActiveDiary(fileId: String, diaryName: String, isHost: Boolean) {
        context.editorDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_DRIVE_FILE_ID] = fileId.trim()
            prefs[Keys.ACTIVE_DIARY_NAME] = diaryName.trim()
            prefs[Keys.IS_DIARY_HOST] = isHost
            prefs.remove(Keys.PENDING_JOIN_FILE_ID)
        }
    }

    suspend fun clearActiveDiary() {
        context.editorDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_DRIVE_FILE_ID)
            prefs.remove(Keys.ACTIVE_DIARY_NAME)
            prefs.remove(Keys.IS_DIARY_HOST)
            prefs.remove(Keys.LAST_SYNCED_AT)
        }
    }

    suspend fun saveLastSyncedAt(timestampMs: Long) {
        context.editorDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestampMs
        }
    }

    suspend fun savePendingJoinFileId(fileId: String) {
        val cleaned = fileId.trim()
        context.editorDataStore.edit { prefs ->
            if (cleaned.isEmpty()) {
                prefs.remove(Keys.PENDING_JOIN_FILE_ID)
            } else {
                prefs[Keys.PENDING_JOIN_FILE_ID] = cleaned
            }
        }
    }
}
