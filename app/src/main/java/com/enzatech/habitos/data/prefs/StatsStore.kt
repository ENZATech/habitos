package com.enzatech.habitos.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.statsDataStore by preferencesDataStore(name = "stats")

@Serializable
data class UserStats(
    val xp: Int = 0,
    val streak: Int = 0,
    val freezeTokens: Int = 0,
    val lastSuccessEpochDay: Long? = null,
    val badDayEpochDay: Long? = null,
    val achievements: Set<String> = emptySet(),
    val successfulEpochDays: Set<Long> = emptySet(),
)

class StatsStore(private val context: Context) {
    private object Keys {
        val xp = intPreferencesKey("xp")
        val streak = intPreferencesKey("streak")
        val tokens = intPreferencesKey("freezeTokens")
        val lastSuccess = longPreferencesKey("lastSuccessEpochDay")
        val badDay = longPreferencesKey("badDayEpochDay")
        val achievements = stringSetPreferencesKey("achievements")
        val successfulDays = stringSetPreferencesKey("successfulEpochDays")
    }
    val stats: Flow<UserStats> = context.statsDataStore.data.map { prefs ->
        UserStats(prefs[Keys.xp] ?: 0, prefs[Keys.streak] ?: 0, prefs[Keys.tokens] ?: 0, prefs[Keys.lastSuccess], prefs[Keys.badDay], prefs[Keys.achievements] ?: emptySet(), prefs[Keys.successfulDays]?.mapNotNull(String::toLongOrNull)?.toSet() ?: emptySet())
    }
    suspend fun update(transform: (UserStats) -> UserStats) {
        context.statsDataStore.edit { prefs ->
            val updated = transform(UserStats(prefs[Keys.xp] ?: 0, prefs[Keys.streak] ?: 0, prefs[Keys.tokens] ?: 0, prefs[Keys.lastSuccess], prefs[Keys.badDay], prefs[Keys.achievements] ?: emptySet(), prefs[Keys.successfulDays]?.mapNotNull(String::toLongOrNull)?.toSet() ?: emptySet()))
            prefs[Keys.xp] = updated.xp
            prefs[Keys.streak] = updated.streak
            prefs[Keys.tokens] = updated.freezeTokens
            updated.lastSuccessEpochDay?.let { prefs[Keys.lastSuccess] = it } ?: prefs.remove(Keys.lastSuccess)
            updated.badDayEpochDay?.let { prefs[Keys.badDay] = it } ?: prefs.remove(Keys.badDay)
            prefs[Keys.achievements] = updated.achievements
            prefs[Keys.successfulDays] = updated.successfulEpochDays.map(Long::toString).toSet()
        }
    }
    suspend fun replace(stats: UserStats) { update { stats } }
}
