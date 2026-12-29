package ru.practicum.android.shoppinglist.core.network

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthCheckApiService
import ru.practicum.android.shoppinglist.core.auth.domain.SessionChecker
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit

class AuthorizedClientTest {

    @get:Rule
    internal val network = TestNetwork()

    private val checkApi get() = network.koin.get<AuthCheckApiService>()
    private val checker get() = network.koin.get<SessionChecker>()

    @Test
    fun checkSendsToken() = runBlocking {
        network.logIn()
        network.respond = { validity(true) }

        assertTrue(checkApi.check().isValid)

        val request = network.sentTo("auth/check").single()
        assertEquals("GET", request.method)
        assertEquals("Bearer access1", request.headers["Authorization"])
    }

    @Test
    fun checkWithoutSessionHasNoToken() = runBlocking {
        network.respond = { validity(false) }

        assertFalse(checkApi.check().isValid)

        assertFalse("Authorization" in network.sent.single().headers)
    }

    @Test
    fun parallelUnauthorizedRequestsRefreshOnce() = runBlocking {
        network.logIn()
        // Столько запросов OkHttp пускает на один хост: они занимают все места, а refresh должен пройти
        val barrier = CyclicBarrier(MAX_REQUESTS_PER_HOST)
        network.respond = { request ->
            when {
                request.path.endsWith("auth/refresh") -> newTokens()
                request.headers["Authorization"] == "Bearer access2" -> validity(true)
                else -> {
                    barrier.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
                    MockResponse().setResponseCode(401)
                }
            }
        }

        val results = withTimeout(TIMEOUT_MILLIS) {
            List(MAX_REQUESTS_PER_HOST) { async { checkApi.check().isValid } }.awaitAll()
        }

        assertTrue(results.all { it })
        assertEquals(1, network.sentTo("auth/refresh").size)
    }

    @Test
    fun invalidTokenIsRefreshedByChecker() = runBlocking {
        network.logIn()
        network.respond = { if (it.path.endsWith("auth/refresh")) newTokens() else validity(false) }

        checker.checkSession()

        assertEquals(SessionState.Authorized("access2", "refresh2", 42L), network.currentSession())
    }

    @Test
    fun rejectedRefreshEndsSession() = runBlocking {
        network.logIn()
        network.respond = {
            if (it.path.endsWith("auth/refresh")) MockResponse().setResponseCode(401) else validity(false)
        }

        checker.checkSession()

        assertEquals(SessionState.Unauthorized, network.currentSession())
    }

    @Test
    fun failedCheckKeepsSession() = runBlocking {
        network.logIn()
        val failures = listOf(
            MockResponse().setResponseCode(503),
            MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST),
        )
        failures.forEach { failure ->
            network.respond = { failure }

            checker.checkSession()

            assertEquals(SessionState.Authorized("access1", "refresh1", 42L), network.currentSession())
        }
        assertTrue(network.sentTo("auth/refresh").isEmpty())
    }

    private fun validity(isValid: Boolean) = MockResponse().setBody("""{"is_valid":$isValid}""")

    private fun newTokens() =
        MockResponse().setBody("""{"access_token":"access2","refresh_token":"refresh2"}""")

    private companion object {
        const val MAX_REQUESTS_PER_HOST = 5
        const val TIMEOUT_MILLIS = 5_000L
    }
}
