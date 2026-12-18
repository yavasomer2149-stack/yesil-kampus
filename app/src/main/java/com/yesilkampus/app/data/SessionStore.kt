package com.yesilkampus.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "session")

/** Oturum belirtecini (JWT) cihazda saklar. */
class SessionStore(private val context: Context) {
    @Volatile
    var cachedToken: String? = null
        private set

    private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Sunucu oturumu reddettiğinde (401) tetiklenir. */
    val unauthorized: SharedFlow<Unit> = _unauthorized

    fun notifyUnauthorized() {
        _unauthorized.tryEmit(Unit)
    }

    suspend fun load(): String? {
        cachedToken = context.dataStore.data.first()[TOKEN]
        return cachedToken
    }

    suspend fun save(token: String) {
        cachedToken = token
        context.dataStore.edit { it[TOKEN] = token }
    }

    suspend fun clear() {
        cachedToken = null
        context.dataStore.edit { it.remove(TOKEN) }
    }

    private companion object {
        val TOKEN = stringPreferencesKey("token")
    }
}
