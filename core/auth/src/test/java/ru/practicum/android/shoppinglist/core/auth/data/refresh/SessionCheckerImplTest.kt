package ru.practicum.android.shoppinglist.core.auth.data.refresh

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthCheckApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.CheckResponseDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.TokenPairDto
import ru.practicum.android.shoppinglist.core.auth.data.storage.StoredSession
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.io.IOException

class SessionCheckerImplTest {

    private val api = FakeAuthApi { TokenPairDto("access2", "refresh2") }

    @Test
    fun validTokenIsKept() = runTest {
        val session = loggedIn()

        session.checker { CheckResponseDto(isValid = true) }.checkSession()

        assertTrue(api.refreshRequests.isEmpty())
        assertEquals("access1", session.accessToken())
    }

    @Test
    fun invalidTokenIsRefreshed() = runTest {
        val session = loggedIn()

        session.checker { CheckResponseDto(isValid = false) }.checkSession()

        assertEquals(listOf("refresh1"), api.refreshRequests)
        assertEquals("access2", session.accessToken())
    }

    @Test
    fun failedCheckKeepsSession() = runTest {
        val failures = listOf(
            IOException("offline"),
            httpError(503),
            SerializationException("html"),
        )
        failures.forEach { failure ->
            val session = loggedIn()

            session.checker { throw failure }.checkSession()

            assertEquals("access1", session.accessToken())
            assertEquals(0, session.cleanups)
        }
        assertTrue(api.refreshRequests.isEmpty())
    }

    @Test
    fun rejectedRefreshAfterCheckEndsSession() = runTest {
        listOf(401, 403).forEach { code ->
            val session = loggedIn()

            session.checker(refreshFailure(httpError(code))) { CheckResponseDto(isValid = false) }.checkSession()

            assertEquals(SessionState.Unauthorized, session.stateHolder.currentSession())
            assertEquals(StoredSession(), session.storage.observeSession().first())
            assertEquals(1, session.cleanups)
        }
    }

    @Test
    fun failedRefreshAfterCheckKeepsSession() = runTest {
        listOf(IOException("offline"), httpError(503)).forEach { failure ->
            val session = loggedIn()

            session.checker(refreshFailure(failure)) { CheckResponseDto(isValid = false) }.checkSession()

            assertEquals("access1", session.accessToken())
            assertEquals(0, session.cleanups)
        }
    }

    @Test
    fun nothingIsCheckedWithoutSession() = runTest {
        var checks = 0
        val session = TestSession(backgroundScope)

        session.checker {
            checks++
            CheckResponseDto(isValid = false)
        }.checkSession()

        assertEquals(0, checks)
        assertTrue(api.refreshRequests.isEmpty())
    }

    private suspend fun TestScope.loggedIn() =
        TestSession(backgroundScope).apply { interactor.onLoginSuccess(oldTokens, USER_ID) }

    private fun refreshFailure(failure: Exception) = FakeAuthApi { throw failure }

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    private fun TestSession.checker(authApi: FakeAuthApi = api, onCheck: () -> CheckResponseDto) = SessionCheckerImpl(
        checkApi = object : AuthCheckApiService {
            override suspend fun check() = onCheck()
        },
        authManager = manager(authApi),
        sessionInteractor = interactor,
    )

    private fun TestSession.accessToken() =
        (stateHolder.currentSession() as SessionState.Authorized).accessToken
}
