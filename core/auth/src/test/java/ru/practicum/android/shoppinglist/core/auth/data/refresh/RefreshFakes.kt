package ru.practicum.android.shoppinglist.core.auth.data.refresh

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.CredentialsDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.RefreshRequestDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.TokenPairDto
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthSessionInteractorImpl
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthStateHolder
import ru.practicum.android.shoppinglist.core.auth.data.storage.AuthDataStore
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.database.cleaner.UserDataCleaner

internal const val USER_ID = 42L
internal val oldTokens = AuthTokens("access1", "refresh1")

/** Настоящая сессия поверх хранилища в памяти. */
internal class TestSession(private val scope: CoroutineScope) {
    var cleanups = 0
    var cleanupError: Exception? = null
    var cleanupGate: CompletableDeferred<Unit>? = null

    private val cleaner = UserDataCleaner {
        cleanupGate?.await()
        cleanupError?.let { throw it }
        cleanups++
    }
    val storage = AuthDataStore(InMemoryPreferences())
    val stateHolder = AuthStateHolder(storage, cleaner, scope)
    val interactor = AuthSessionInteractorImpl(stateHolder)

    fun manager(api: AuthApiService) = AuthManager(api, stateHolder, scope)
}

internal class FakeAuthApi(
    private val onRefresh: suspend (refreshToken: String) -> TokenPairDto,
) : AuthApiService {
    val refreshRequests = mutableListOf<String>()

    override suspend fun refresh(body: RefreshRequestDto): TokenPairDto {
        refreshRequests += body.refreshToken
        return onRefresh(body.refreshToken)
    }

    override suspend fun register(body: CredentialsDto) = error("not used")
    override suspend fun login(body: CredentialsDto) = error("not used")
    override suspend fun recoverPassword(email: String) = error("not used")
}

private class InMemoryPreferences : DataStore<Preferences> {
    override val data = MutableStateFlow(emptyPreferences())

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        transform(data.value).also { data.value = it }
}
