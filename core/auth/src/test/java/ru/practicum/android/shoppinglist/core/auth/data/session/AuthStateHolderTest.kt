package ru.practicum.android.shoppinglist.core.auth.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.practicum.android.shoppinglist.core.auth.data.storage.AuthDataStore
import ru.practicum.android.shoppinglist.core.auth.data.storage.StoredSession
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.core.database.cleaner.UserDataCleaner
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthStateHolderTest {

    private val preferences = FakePreferences()
    private val storage = AuthDataStore(preferences)
    private val cleaner = FakeUserDataCleaner()

    private fun TestScope.holder() = AuthStateHolder(storage, cleaner, backgroundScope)

    private fun TestScope.interactor(holder: AuthStateHolder = holder()) = AuthSessionInteractorImpl(holder)

    @Test
    fun savedSessionIsRestored() = runTest {
        storage.saveSession(tokens, USER_ID)

        val holder = holder()

        assertEquals(authorized, holder.observeSession().first())
        assertEquals(authorized, holder.currentSession())
    }

    @Test
    fun emptyStorageGivesUnauthorized() = runTest {
        assertEquals(SessionState.Unauthorized, holder().observeSession().first())
    }

    @Test
    fun blankTokenGivesUnauthorized() = runTest {
        listOf(AuthTokens("", "refresh"), AuthTokens("access", " ")).forEach { broken ->
            storage.saveSession(broken, USER_ID)

            assertEquals(SessionState.Unauthorized, holder().observeSession().first())
        }
    }

    @Test
    fun missingUserIdGivesUnauthorized() = runTest {
        storage.saveTokens(tokens)

        assertEquals(SessionState.Unauthorized, holder().observeSession().first())
    }

    @Test
    fun nothingIsEmittedUntilRestored() = runTest {
        storage.saveSession(tokens, USER_ID)
        preferences.readGate = CompletableDeferred()
        val holder = holder()

        holder.observeSession().test {
            runCurrent()
            expectNoEvents()
            preferences.readGate?.complete(Unit)
            assertEquals(authorized, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun loginBeforeRestoreIsNotOverwritten() = runTest {
        preferences.readGate = CompletableDeferred()
        val holder = holder()
        val login = launch { interactor(holder).onLoginSuccess(tokens, USER_ID) }
        runCurrent()

        preferences.readGate?.complete(Unit)
        login.join()
        runCurrent()

        assertEquals(authorized, holder.currentSession())
    }

    @Test
    fun loginIsKeptInMemoryAndStorage() = runTest {
        val interactor = interactor()

        interactor.onLoginSuccess(tokens, USER_ID)

        assertEquals(authorized, interactor.observeSession().first())
        assertEquals(authorized, holder().observeSession().first())
        assertEquals(0, cleaner.calls)
    }

    @Test
    fun loginWorksWhenStorageFails() = runTest {
        val interactor = interactor()
        preferences.writeError = IOException("write")

        interactor.onLoginSuccess(tokens, USER_ID)

        assertEquals(authorized, interactor.observeSession().first())
    }

    @Test
    fun refreshReplacesTokensAndKeepsUser() = runTest {
        val interactor = interactor()
        interactor.onLoginSuccess(tokens, USER_ID)

        interactor.onTokensRefreshed(newTokens)

        val expected = SessionState.Authorized("access2", "refresh2", USER_ID)
        assertEquals(expected, interactor.observeSession().first())
        assertEquals(expected, holder().observeSession().first())
    }

    @Test
    fun lateRefreshDoesNotReviveSession() = runTest {
        val interactor = interactor()
        interactor.onLoginSuccess(tokens, USER_ID)
        interactor.logout()

        interactor.onTokensRefreshed(newTokens)

        assertEquals(SessionState.Unauthorized, interactor.observeSession().first())
        assertEquals(StoredSession(), storage.observeSession().first())
    }

    @Test
    fun logoutClearsEverything() = runTest {
        assertSessionEnds { logout() }
    }

    @Test
    fun expirationClearsEverything() = runTest {
        assertSessionEnds { onSessionExpired() }
    }

    @Test
    fun repeatedExpirationClearsOnce() = runTest {
        val interactor = interactor()
        interactor.onLoginSuccess(tokens, USER_ID)

        repeat(2) { launch { interactor.onSessionExpired() } }
        runCurrent()

        assertEquals(1, cleaner.calls)
    }

    @Test
    fun userDataIsKeptWhenThereIsNoSession() = runTest {
        val interactor = interactor()

        interactor.onSessionExpired()
        interactor.logout()

        assertEquals(0, cleaner.calls)
    }

    @Test
    fun failedCleanupKeepsSessionSoLogoutCanBeRepeated() = runTest {
        val interactor = interactor()
        interactor.onLoginSuccess(tokens, USER_ID)
        cleaner.error = IllegalStateException("database")

        val result = runCatching { interactor.logout() }

        assertTrue(result.isFailure)
        assertEquals(authorized, interactor.observeSession().first())
        assertEquals("access", storage.observeSession().first().accessToken)

        cleaner.error = null
        interactor.logout()
        assertEquals(SessionState.Unauthorized, interactor.observeSession().first())
    }

    @Test
    fun loginDuringLogoutWaitsForCleanup() = runTest {
        val holder = holder()
        val interactor = interactor(holder)
        interactor.onLoginSuccess(tokens, USER_ID)
        cleaner.gate = CompletableDeferred()

        launch { interactor.logout() }
        runCurrent()
        launch { interactor.onLoginSuccess(newTokens, OTHER_USER_ID) }
        runCurrent()
        assertEquals(authorized, holder.currentSession())

        cleaner.gate?.complete(Unit)
        runCurrent()

        val expected = SessionState.Authorized("access2", "refresh2", OTHER_USER_ID)
        assertEquals(expected, holder.currentSession())
        assertEquals(expected, holder().observeSession().first())
    }

    @Test
    fun cancelledLogoutIsCompleted() = runTest {
        val holder = holder()
        val interactor = interactor(holder)
        interactor.onLoginSuccess(tokens, USER_ID)
        cleaner.gate = CompletableDeferred()
        val logout = launch { interactor.logout() }
        runCurrent()

        logout.cancel()
        cleaner.gate?.complete(Unit)
        logout.join()

        assertEquals(SessionState.Unauthorized, holder.currentSession())
        assertEquals(StoredSession(), storage.observeSession().first())
    }

    private suspend fun TestScope.assertSessionEnds(end: suspend AuthSessionInteractorImpl.() -> Unit) {
        val holder = holder()
        val interactor = interactor(holder)
        interactor.onLoginSuccess(tokens, USER_ID)

        interactor.observeSession().test {
            assertEquals(authorized, awaitItem())
            interactor.end()
            assertEquals(SessionState.Unauthorized, awaitItem())
            expectNoEvents()
        }

        assertEquals(SessionState.Unauthorized, holder.currentSession())
        assertEquals(StoredSession(), storage.observeSession().first())
        assertEquals(1, cleaner.calls)
    }

    private class FakePreferences : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        var readGate: CompletableDeferred<Unit>? = null
        var writeError: IOException? = null

        override val data: Flow<Preferences> = flow {
            readGate?.await()
            emitAll(state)
        }

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            writeError?.let { throw it }
            return transform(state.value).also { state.value = it }
        }
    }

    private class FakeUserDataCleaner : UserDataCleaner {
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null
        var error: Exception? = null

        override suspend fun clearUserData() {
            gate?.await()
            error?.let { throw it }
            calls++
        }
    }

    private companion object {
        const val USER_ID = 42L
        const val OTHER_USER_ID = 43L
        val tokens = AuthTokens("access", "refresh")
        val newTokens = AuthTokens("access2", "refresh2")
        val authorized = SessionState.Authorized("access", "refresh", USER_ID)
    }
}
