package ru.practicum.android.shoppinglist.core.network

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.AuthResponseDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.CredentialsDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.ErrorDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.RefreshRequestDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.TokenPairDto
import ru.practicum.android.shoppinglist.core.network.di.BASE_URL

class AuthApiTest {

    @get:Rule
    internal val network = TestNetwork()

    private val api get() = network.koin.get<AuthApiService>()
    private val credentials = CredentialsDto("user@example.com", "password")

    @Test
    fun baseUrlEndsWithSlash() = assertTrue(BASE_URL.endsWith("/functions/v1/"))

    @Test
    fun registrationAndLoginSendCredentials() = runBlocking {
        // Незнакомое поле не мешает разобрать ответ, user_id больше Int
        network.respond = {
            MockResponse().setBody(
                """{"access_token":"a","refresh_token":"r","user_id":5000000000,"new_field":1}""",
            )
        }
        val expected = AuthResponseDto("a", "r", 5_000_000_000L)

        assertEquals(expected, api.register(credentials))
        assertEquals(expected, api.login(credentials))

        assertEquals(
            listOf("/functions/v1/auth/registration", "/functions/v1/auth/login"),
            network.sent.map { it.path },
        )
        network.sent.forEach { request ->
            assertEquals("POST", request.method)
            assertEquals("""{"email":"user@example.com","password":"password"}""", request.body)
        }
    }

    @Test
    fun refreshSendsRefreshToken() = runBlocking {
        network.respond = { MockResponse().setBody("""{"access_token":"a","refresh_token":"r"}""") }

        assertEquals(TokenPairDto("a", "r"), api.refresh(RefreshRequestDto("old")))

        val request = network.sentTo("auth/refresh").single()
        assertEquals("""{"refresh_token":"old"}""", request.body)
    }

    @Test
    fun recoverySendsEmailInHeaderWithoutBody() = runBlocking {
        api.recoverPassword("user@example.com")

        val request = network.sentTo("auth/recovery").single()
        assertEquals("POST", request.method)
        assertEquals("user@example.com", request.headers["email"])
        assertEquals("", request.body)
    }

    @Test
    fun errorBodyIsReadable() {
        network.respond = {
            MockResponse().setResponseCode(409).setBody("""{"code":"USER_EXISTS","message":"exists"}""")
        }

        val error = assertThrows(HttpException::class.java) { runBlocking { api.register(credentials) } }

        assertEquals(409, error.code())
        val body = error.response()?.errorBody()?.string().orEmpty()
        assertEquals(ErrorDto("USER_EXISTS", "exists"), Json.decodeFromString<ErrorDto>(body))
    }

    @Test
    fun authRequestsNeitherSendTokenNorRefresh() {
        network.logIn()
        network.respond = { MockResponse().setResponseCode(401) }

        assertThrows(HttpException::class.java) { runBlocking { api.login(credentials) } }
        assertThrows(HttpException::class.java) { runBlocking { api.refresh(RefreshRequestDto("old")) } }

        assertEquals(2, network.sent.size)
        assertTrue(network.sent.none { "Authorization" in it.headers })
    }

    @Test
    fun ttlHeaderIsSentOnlyInDebugWhenSessionStarts() = runBlocking {
        network.respond = {
            MockResponse().setBody("""{"access_token":"a","refresh_token":"r","user_id":1}""")
        }

        api.register(credentials)
        api.login(credentials)
        api.refresh(RefreshRequestDto("old"))
        api.recoverPassword("user@example.com")

        val withTtl = network.sent.filter { "X-Debug-Access-Ttl" in it.headers }.map { it.path }
        // CI запускает тесты и для release, там отладочного заголовка быть не должно
        val expected = if (BuildConfig.DEBUG) {
            listOf("/functions/v1/auth/registration", "/functions/v1/auth/login")
        } else {
            emptyList()
        }
        assertEquals(4, network.sent.size)
        assertEquals(expected, withTtl)
    }
}
