package ru.practicum.android.shoppinglist.core.auth.data.refresh

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit

class TokenAuthenticatorTest {

    private val server = MockWebServer()
    private val session = TestSession(CoroutineScope(Dispatchers.Default))

    private val dataTokens = CopyOnWriteArrayList<String?>()
    private val refreshBodies = CopyOnWriteArrayList<String>()

    private var onData: (token: String?) -> MockResponse = { token ->
        MockResponse().setResponseCode(if (token == "Bearer access2") 200 else 401)
    }
    private var onRefresh: () -> MockResponse = { newPair("access2") }

    private val client by lazy {
        val authApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create<AuthApiService>()
        OkHttpClient.Builder()
            .authenticator(TokenAuthenticator(session.manager(authApi)))
            .build()
    }

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.path == "/auth/refresh") {
                    refreshBodies += request.body.readUtf8()
                    onRefresh()
                } else {
                    val token = request.getHeader("Authorization")
                    dataTokens += token
                    onData(token)
                }
        }
        server.start()
        runBlocking { session.interactor.onLoginSuccess(oldTokens, USER_ID) }
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun requestIsRepeatedWithNewToken() {
        assertEquals(200, get())

        assertEquals(listOf("Bearer access1", "Bearer access2"), dataTokens)
        assertEquals(listOf("""{"refresh_token":"refresh1"}"""), refreshBodies)
    }

    @Test
    fun parallelRequestsRefreshOnce() = runBlocking {
        // Оба запроса получают 401 одновременно
        val barrier = CyclicBarrier(2)
        onData = { token ->
            if (token == "Bearer access2") {
                MockResponse()
            } else {
                barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                MockResponse().setResponseCode(401)
            }
        }

        val codes = List(2) { async(Dispatchers.IO) { get() } }.awaitAll()

        assertEquals(listOf(200, 200), codes)
        assertEquals(1, refreshBodies.size)
        assertEquals(2, dataTokens.count { it == "Bearer access2" })
    }

    @Test
    fun requestStopsAfterFiveAttempts() {
        var pair = 1
        onData = { MockResponse().setResponseCode(401) }
        onRefresh = { newPair("access${++pair}") }

        assertEquals(401, get())

        assertEquals(List(5) { "Bearer access${it + 1}" }, dataTokens)
        assertEquals(4, refreshBodies.size)
    }

    @Test
    fun rejectedRefreshEndsSession() {
        onRefresh = {
            MockResponse().setResponseCode(401).setBody("""{"code":"INVALID_REFRESH_TOKEN","message":""}""")
        }

        assertEquals(401, get())

        assertEquals(1, dataTokens.size)
        assertEquals(SessionState.Unauthorized, session.stateHolder.currentSession())
        assertEquals(1, session.cleanups)
    }

    @Test
    fun lostConnectionKeepsSession() {
        onRefresh = { MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST) }

        assertEquals(401, get())

        assertEquals(1, dataTokens.size)
        assertEquals(SessionState.Authorized("access1", "refresh1", USER_ID), session.stateHolder.currentSession())
        assertEquals(0, session.cleanups)
    }

    @Test
    fun unreadableAnswerKeepsSession() {
        onRefresh = { MockResponse().setBody("<html></html>") }

        assertEquals(401, get())

        assertEquals(0, session.cleanups)
    }

    private fun get(): Int {
        val request = Request.Builder()
            .url(server.url("/data"))
            .header("Authorization", "Bearer access1")
            .build()
        return client.newCall(request).execute().use { it.code }
    }

    private fun newPair(access: String) =
        MockResponse().setBody("""{"access_token":"$access","refresh_token":"refresh2"}""")

    private companion object {
        const val TIMEOUT_SECONDS = 5L
    }
}
