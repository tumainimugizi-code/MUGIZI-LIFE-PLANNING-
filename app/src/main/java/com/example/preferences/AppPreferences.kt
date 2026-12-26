package com.example.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mylife2027_prefs")

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class UserPrefs(
    val languageCode: String = "sw", // Kiswahili by default per user request
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val activeMemberId: Long = 1L,
    val soundEnabled: Boolean = true,
    val demoSeeded: Boolean = false
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_MEMBER_ID = longPreferencesKey("active_member_id")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DEMO_SEEDED = booleanPreferencesKey("demo_seeded")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            languageCode = prefs[Keys.LANGUAGE] ?: "sw",
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            activeMemberId = prefs[Keys.ACTIVE_MEMBER_ID] ?: 1L,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            demoSeeded = prefs[Keys.DEMO_SEEDED] ?: false
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = if (code == "en") "en" else "sw" }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setActiveMember(memberId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_MEMBER_ID] = memberId }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setDemoSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.DEMO_SEEDED] = seeded }
    }
}
