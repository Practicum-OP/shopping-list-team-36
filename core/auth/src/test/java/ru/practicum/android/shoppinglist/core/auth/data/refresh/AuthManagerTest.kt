package ru.practicum.android.shoppinglist.core.auth.data.refresh

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import ru.practicum.android.shoppinglist.core.auth.data.dto.TokenPairDto
import ru.practicum.android.shoppinglist.core.auth.data.storage.StoredSession
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthManagerTest {

    @Test
    fun refreshSavesNewTokensAndKeepsUser() = runTest {
        val session = loggedIn()
        val api = FakeAuthApi { newPair }
        val manager = session.manager(api)

        val result = manager.refreshTokens("access1")

        assertEquals(RefreshResult.Success("access2"), result)
        assertEquals(listOf("refresh1"), api.refreshRequests)
        assertEquals("access2", manager.currentAccessToken())
        assertEquals(refreshed, session.stateHolder.currentSession())
        assertEquals("refresh2", session.storage.observeSession().first().refreshToken)
    }

    @Test
    fun parallelCallsSendOneRequest() = runTest {
        val gate = CompletableDeferred<Unit>()
        val api = FakeAuthApi {
            gate.await()
            newPair
        }
        val manager = loggedIn().manager(api)

        val calls = List(3) { async { manager.refreshTokens("access1") } }
        runCurrent()
        gate.complete(Unit)

        assertEquals(List(3) { RefreshResult.Success("access2") }, calls.awaitAll())
        assertEquals(1, api.refreshRequests.size)
    }

    @Test
    fun parallelCallsShareFailure() = runTest {
        val gate = CompletableDeferred<Unit>()
        val api = FakeAuthApi {
            gate.await()
            throw IOException("offline")
        }
        val manager = loggedIn().manager(api)

        val calls = List(3) { async { manager.refreshTokens("access1") } }
        runCurrent()
        gate.complete(Unit)

        assertEquals(List(3) { RefreshResult.NetworkError }, calls.awaitAll())
        assertEquals(1, api.refreshRequests.size)
    }

    @Test
    fun outdatedTokenGetsCurrentOneWithoutRequest() = runTest {
        val api = FakeAuthApi { newPair }
        val manager = loggedIn().manager(api)

        assertEquals(RefreshResult.Success("access1"), manager.refreshTokens("access0"))
        assertEquals(RefreshResult.Success("access1"), manager.refreshTokens(null))
        assertTrue(api.refreshRequests.isEmpty())
    }

    @Test
    fun noRequestWithoutSession() = runTest {
        val session = TestSession(backgroundScope)
        val api = FakeAuthApi { newPair }
        val manager = session.manager(api)

        assertEquals(RefreshResult.SessionExpired, manager.refreshTokens(null))
        assertNull(manager.currentAccessToken())
        assertTrue(api.refreshRequests.isEmpty())
        assertEquals(0, session.cleanups)
    }

    @Test
    fun rejectedRefreshEndsSession() = runTest {
        listOf(401, 403).forEach { code -> assertSessionEnds { throw httpError(code) } }
    }

    @Test
    fun blankTokensEndSession() = runTest {
        assertSessionEnds { TokenPairDto("", "refresh2") }
        assertSessionEnds { TokenPairDto("access2", " ") }
    }

    @Test
    fun failuresKeepSessionAndData() = runTest {
        val failures = listOf(
            IOException("offline"),
            httpError(400),
            httpError(500),
            httpError(503),
            SerializationException("html"),
        )
        failures.forEach { failure ->
            val session = loggedIn()

            val result = session.manager(FakeAuthApi { throw failure }).refreshTokens("access1")

            assertEquals(RefreshResult.NetworkError, result)
            assertEquals(authorized, session.stateHolder.currentSession())
            assertEquals("refresh1", session.storage.observeSession().first().refreshToken)
            assertEquals(0, session.cleanups)
        }
    }

    @Test
    fun refreshCanBeRepeatedAfterFailure() = runTest {
        var isOnline = false
        val manager = loggedIn().manager(FakeAuthApi { if (isOnline) newPair else throw IOException("offline") })
        assertEquals(RefreshResult.NetworkError, manager.refreshTokens("access1"))

        isOnline = true

        assertEquals(RefreshResult.Success("access2"), manager.refreshTokens("access1"))
    }

    @Test
    fun failedCleanupDoesNotThrowAndIsRepeated() = runTest {
        val session = loggedIn()
        val manager = session.manager(FakeAuthApi { throw httpError(401) })
        session.cleanupError = IOException("disk")

        // Сессия ещё жива, поэтому не SessionExpired
        assertEquals(RefreshResult.NetworkError, manager.refreshTokens("access1"))
        assertEquals(authorized, session.stateHolder.currentSession())

        session.cleanupError = null
        assertEquals(RefreshResult.SessionExpired, manager.refreshTokens("access1"))
        assertEquals(SessionState.Unauthorized, session.stateHolder.currentSession())
    }

    @Test
    fun lateAnswerDoesNotReviveSessionAfterLogout() = runTest {
        val session = loggedIn()
        val gate = CompletableDeferred<TokenPairDto>()
        val refresh = async { session.manager(FakeAuthApi { gate.await() }).refreshTokens("access1") }
        runCurrent()

        session.interactor.logout()
        gate.complete(newPair)

        assertEquals(RefreshResult.SessionExpired, refresh.await())
        assertEquals(SessionState.Unauthorized, session.stateHolder.currentSession())
        assertEquals(StoredSession(), session.storage.observeSession().first())
    }

    @Test
    fun lateAnswerDoesNotTouchNextUser() = runTest {
        val answers = listOf<() -> TokenPairDto>({ newPair }, { throw httpError(401) })
        answers.forEach { answer ->
            val session = loggedIn()
            val gate = CompletableDeferred<Unit>()
            val api = FakeAuthApi {
                gate.await()
                answer()
            }
            val refresh = async { session.manager(api).refreshTokens("access1") }
            runCurrent()

            session.interactor.logout()
            session.interactor.onLoginSuccess(AuthTokens("other", "otherRefresh"), OTHER_USER_ID)
            gate.complete(Unit)

            assertEquals(RefreshResult.Success("other"), refresh.await())
            assertEquals(
                SessionState.Authorized("other", "otherRefresh", OTHER_USER_ID),
                session.stateHolder.currentSession(),
            )
            assertEquals(1, session.cleanups)
        }
    }

    @Test
    fun answerDuringLogoutDoesNotTouchNextUser() = runTest {
        val answers = listOf<() -> TokenPairDto>({ newPair }, { throw httpError(401) })
        answers.forEach { answer ->
            val session = loggedIn()
            val answerGate = CompletableDeferred<Unit>()
            val api = FakeAuthApi {
                answerGate.await()
                answer()
            }
            val refresh = async { session.manager(api).refreshTokens("access1") }
            runCurrent()

            // Выход ещё очищает данные, вход ждёт очереди, и в этот момент приходит ответ refresh
            val cleanupGate = CompletableDeferred<Unit>()
            session.cleanupGate = cleanupGate
            launch { session.interactor.logout() }
            runCurrent()
            launch { session.interactor.onLoginSuccess(AuthTokens("other", "otherRefresh"), OTHER_USER_ID) }
            runCurrent()
            answerGate.complete(Unit)
            runCurrent()
            cleanupGate.complete(Unit)

            assertEquals(RefreshResult.Success("other"), refresh.await())
            assertEquals(
                SessionState.Authorized("other", "otherRefresh", OTHER_USER_ID),
                session.stateHolder.currentSession(),
            )
            assertEquals(1, session.cleanups)
        }
    }

    @Test
    fun cancelledCallStillSavesTokens() = runTest {
        val session = loggedIn()
        val gate = CompletableDeferred<TokenPairDto>()
        val refresh = launch { session.manager(FakeAuthApi { gate.await() }).refreshTokens("access1") }
        runCurrent()

        refresh.cancel()
        gate.complete(newPair)
        refresh.join()
        runCurrent()

        assertEquals(refreshed, session.stateHolder.currentSession())
    }

    private suspend fun TestScope.loggedIn() =
        TestSession(backgroundScope).apply { interactor.onLoginSuccess(oldTokens, USER_ID) }

    private suspend fun TestScope.assertSessionEnds(answer: suspend (String) -> TokenPairDto) {
        val session = loggedIn()

        val result = session.manager(FakeAuthApi(answer)).refreshTokens("access1")

        assertEquals(RefreshResult.SessionExpired, result)
        assertEquals(SessionState.Unauthorized, session.stateHolder.currentSession())
        assertEquals(StoredSession(), session.storage.observeSession().first())
        assertEquals(1, session.cleanups)
    }

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    private companion object {
        const val OTHER_USER_ID = 43L
        val newPair = TokenPairDto("access2", "refresh2")
        val authorized = SessionState.Authorized("access1", "refresh1", USER_ID)
        val refreshed = SessionState.Authorized("access2", "refresh2", USER_ID)
    }
}
