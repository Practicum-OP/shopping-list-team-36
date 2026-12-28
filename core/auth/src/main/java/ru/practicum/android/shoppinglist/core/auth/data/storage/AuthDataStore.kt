package ru.practicum.android.shoppinglist.core.auth.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import java.io.IOException

/** Токены и id пользователя в отдельном файле DataStore. */
internal class AuthDataStore(private val dataStore: DataStore<Preferences>) {

    fun observeSession(): Flow<StoredSession> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences ->
            StoredSession(
                accessToken = preferences[ACCESS_TOKEN],
                refreshToken = preferences[REFRESH_TOKEN],
                userId = preferences[USER_ID],
                authStatus = preferences[AUTH_STATUS],
            )
        }
        .distinctUntilChanged()

    /** Вход или регистрация: вся сессия записывается одной транзакцией. */
    suspend fun saveSession(tokens: AuthTokens, userId: Long) {
        dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN] = tokens.accessToken
            preferences[REFRESH_TOKEN] = tokens.refreshToken
            preferences[USER_ID] = userId
            preferences[AUTH_STATUS] = STATUS_AUTHORIZED
        }
    }

    /** Обновление токенов: user_id не меняется, в ответе auth/refresh его нет. */
    suspend fun saveTokens(tokens: AuthTokens) {
        dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN] = tokens.accessToken
            preferences[REFRESH_TOKEN] = tokens.refreshToken
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    companion object {
        const val STATUS_AUTHORIZED = "authorized"

        private val ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val USER_ID = longPreferencesKey("user_id")
        private val AUTH_STATUS = stringPreferencesKey("auth_status")
    }
}
