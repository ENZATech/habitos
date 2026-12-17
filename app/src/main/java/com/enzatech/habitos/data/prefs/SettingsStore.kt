package com.enzatech.habitos.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Serializable
data class AppSettings(
    val themeMode: String = "SYSTEM",
    val accentKey: String = "INDIGO",
    val bufferMultiplier: Float = 1.5f,
    val reminderLeadMin: Int = 10,
    val onboardingDone: Boolean = false,
    val reminderPermissionAsked: Boolean = false,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("themeMode")
        val accent = stringPreferencesKey("accentKey")
        val buffer = floatPreferencesKey("bufferMultiplier")
        val reminderLead = intPreferencesKey("reminderLeadMin")
        val onboarding = booleanPreferencesKey("onboardingDone")
        val permissionAsked = booleanPreferencesKey("reminderPermissionAsked")
    }
    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(prefs[Keys.theme] ?: "SYSTEM", prefs[Keys.accent] ?: "INDIGO", prefs[Keys.buffer] ?: 1.5f, prefs[Keys.reminderLead] ?: 10, prefs[Keys.onboarding] ?: false, prefs[Keys.permissionAsked] ?: false)
    }
    suspend fun setTheme(value: String) { context.settingsDataStore.edit { it[Keys.theme] = value } }
    suspend fun setAccent(value: String) { context.settingsDataStore.edit { it[Keys.accent] = value } }
    suspend fun setBuffer(value: Float) { context.settingsDataStore.edit { it[Keys.buffer] = value.coerceIn(1f, 2f) } }
    suspend fun setReminderLead(value: Int) { context.settingsDataStore.edit { it[Keys.reminderLead] = value.coerceIn(0, 30) } }
    suspend fun setOnboardingDone(value: Boolean) { context.settingsDataStore.edit { it[Keys.onboarding] = value } }
    suspend fun setReminderPermissionAsked(value: Boolean) { context.settingsDataStore.edit { it[Keys.permissionAsked] = value } }
    suspend fun replace(settings: AppSettings) { context.settingsDataStore.edit { prefs -> prefs[Keys.theme] = settings.themeMode; prefs[Keys.accent] = settings.accentKey; prefs[Keys.buffer] = settings.bufferMultiplier; prefs[Keys.reminderLead] = settings.reminderLeadMin; prefs[Keys.onboarding] = settings.onboardingDone; prefs[Keys.permissionAsked] = settings.reminderPermissionAsked } }
}
