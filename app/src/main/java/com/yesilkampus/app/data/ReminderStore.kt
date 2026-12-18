package com.yesilkampus.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderStore by preferencesDataStore(name = "reminder")

data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 30,
    /** Bildirim metni için son bilinen seri. */
    val streak: Int = 0,
    /** Son kayıt girilen gün (YYYY-AA-GG); o gün zaten girildiyse hatırlatma atlanır. */
    val lastLoggedDate: String? = null,
)

/** Günlük hatırlatıcı ayarları ve bildirimde kullanılan küçük ilerleme önbelleği. */
class ReminderStore(private val context: Context) {
    val settings: Flow<ReminderSettings> = context.reminderStore.data.map { p ->
        ReminderSettings(
            enabled = p[ENABLED] ?: false,
            hour = p[HOUR] ?: 20,
            minute = p[MINUTE] ?: 30,
            streak = p[STREAK] ?: 0,
            lastLoggedDate = p[LAST_LOGGED],
        )
    }

    suspend fun current(): ReminderSettings = settings.first()

    suspend fun setEnabled(enabled: Boolean) = context.reminderStore.edit { it[ENABLED] = enabled }

    suspend fun setTime(hour: Int, minute: Int) = context.reminderStore.edit {
        it[HOUR] = hour
        it[MINUTE] = minute
    }

    suspend fun saveProgress(streak: Int, loggedToday: String?) = context.reminderStore.edit {
        it[STREAK] = streak
        if (loggedToday != null) it[LAST_LOGGED] = loggedToday
    }

    suspend fun clearProgress() = context.reminderStore.edit {
        it.remove(STREAK)
        it.remove(LAST_LOGGED)
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val HOUR = intPreferencesKey("hour")
        val MINUTE = intPreferencesKey("minute")
        val STREAK = intPreferencesKey("streak")
        val LAST_LOGGED = stringPreferencesKey("last_logged")
    }
}
