package ru.practicum.android.shoppinglist.feature.auth.domain.interactor

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthRepositoryResult
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.repository.AuthRepository

class AuthInteractorImplTest {

    private val repository = FakeAuthRepository()
    private val session = FakeAuthSessionInteractor()
    private val interactor = AuthInteractorImpl(
        repository = repository,
        sessionInteractor = session,
    )
    private val tokens = AuthTokens(accessToken = "access-token", refreshToken = "refresh-token")

    @Test
    fun loginTrimsEmailAndUpdatesSessionOnSuccess() = runTest {
        val result = interactor.login("  $EMAIL  ", PASSWORD)

        assertEquals(AuthResult.Success, result)
        assertEquals(listOf(EMAIL to PASSWORD), repository.loginRequests)
        assertEquals(listOf(tokens to USER_ID), session.loginSuccesses)
    }

    @Test
    fun loginReturnsFailureAndDoesNotUpdateSession() = runTest {
        repository.loginResult = AuthRepositoryResult.Failure(AuthError.INVALID_CREDENTIALS)

        val result = interactor.login(EMAIL, PASSWORD)

        assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), result)
        assertTrue(session.loginSuccesses.isEmpty())
    }

    @Test
    fun registerTrimsEmailAndUpdatesSessionOnSuccess() = runTest {
        val result = interactor.register("  $EMAIL  ", PASSWORD)

        assertEquals(AuthResult.Success, result)
        assertEquals(listOf(EMAIL to PASSWORD), repository.registerRequests)
        assertEquals(listOf(tokens to USER_ID), session.loginSuccesses)
    }

    @Test
    fun registerReturnsFailureAndDoesNotUpdateSession() = runTest {
        repository.registerResult = AuthRepositoryResult.Failure(AuthError.USER_EXISTS)

        val result = interactor.register(EMAIL, PASSWORD)

        assertEquals(AuthResult.Failure(AuthError.USER_EXISTS), result)
        assertTrue(session.loginSuccesses.isEmpty())
    }

    @Test
    fun recoverPasswordTrimsEmailAndDoesNotUpdateSession() = runTest {
        val result = interactor.recoverPassword("  $EMAIL  ")

        assertEquals(AuthResult.Success, result)
        assertEquals(listOf(EMAIL), repository.recoveryRequests)
        assertTrue(session.loginSuccesses.isEmpty())
    }

    @Test
    fun recoverPasswordReturnsFailure() = runTest {
        repository.recoveryResult = AuthResult.Failure(AuthError.NETWORK)

        val result = interactor.recoverPassword(EMAIL)

        assertEquals(AuthResult.Failure(AuthError.NETWORK), result)
        assertTrue(session.loginSuccesses.isEmpty())
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val PASSWORD = "password123"
        const val USER_ID = 7L
    }
}

private class FakeAuthRepository : AuthRepository {
    var loginResult: AuthRepositoryResult = AuthRepositoryResult.Success(
        tokens = AuthTokens(accessToken = "access-token", refreshToken = "refresh-token"),
        userId = 7L,
    )
    var registerResult: AuthRepositoryResult = loginResult
    var recoveryResult: AuthResult = AuthResult.Success

    val loginRequests = mutableListOf<Pair<String, String>>()
    val registerRequests = mutableListOf<Pair<String, String>>()
    val recoveryRequests = mutableListOf<String>()

    override suspend fun register(email: String, password: String): AuthRepositoryResult {
        registerRequests += email to password
        return registerResult
    }

    override suspend fun login(email: String, password: String): AuthRepositoryResult {
        loginRequests += email to password
        return loginResult
    }

    override suspend fun recoverPassword(email: String): AuthResult {
        recoveryRequests += email
        return recoveryResult
    }
}

private class FakeAuthSessionInteractor : AuthSessionInteractor {
    val loginSuccesses = mutableListOf<Pair<AuthTokens, Long>>()

    override fun observeSession(): Flow<SessionState> = MutableStateFlow(SessionState.Unauthorized)

    override suspend fun onLoginSuccess(tokens: AuthTokens, userId: Long) {
        loginSuccesses += tokens to userId
    }

    override suspend fun onTokensRefreshed(tokens: AuthTokens) = Unit

    override suspend fun logout() = Unit

    override suspend fun onSessionExpired() = Unit
}
