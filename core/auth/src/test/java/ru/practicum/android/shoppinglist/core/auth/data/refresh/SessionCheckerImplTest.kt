package ru.practicum.android.shoppinglist.core.auth.data.refresh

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
            HttpException(Response.error<Any>(503, "".toResponseBody())),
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

    private fun TestSession.checker(onCheck: () -> CheckResponseDto) = SessionCheckerImpl(
        checkApi = object : AuthCheckApiService {
            override suspend fun check() = onCheck()
        },
        authManager = manager(api),
        sessionInteractor = interactor,
    )

    private fun TestSession.accessToken() =
        (stateHolder.currentSession() as SessionState.Authorized).accessToken
}
