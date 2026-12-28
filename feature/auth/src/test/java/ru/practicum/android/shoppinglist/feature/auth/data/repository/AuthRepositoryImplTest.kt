package ru.practicum.android.shoppinglist.feature.auth.data.repository

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.AuthResponseDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.CredentialsDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.RefreshRequestDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.TokenPairDto
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthRepositoryResult
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult

class AuthRepositoryImplTest {

    private val api = FakeAuthApiService()
    private val repository = AuthRepositoryImpl(api)

    @Test
    fun loginReturnsTokensAndUserId() = runTest {
        api.loginResponse = AuthResponseDto(
            accessToken = ACCESS_TOKEN,
            refreshToken = REFRESH_TOKEN,
            userId = USER_ID,
        )

        val result = repository.login(EMAIL, PASSWORD)

        assertEquals(
            AuthRepositoryResult.Success(
                tokens = AuthTokens(accessToken = ACCESS_TOKEN, refreshToken = REFRESH_TOKEN),
                userId = USER_ID,
            ),
            result,
        )
        assertEquals(EMAIL, api.lastLoginEmail)
        assertEquals(PASSWORD, api.lastLoginPassword)
    }

    @Test
    fun registerReturnsTokensAndUserId() = runTest {
        api.registerResponse = AuthResponseDto(
            accessToken = ACCESS_TOKEN,
            refreshToken = REFRESH_TOKEN,
            userId = USER_ID,
        )

        val result = repository.register(EMAIL, PASSWORD)

        assertEquals(
            AuthRepositoryResult.Success(
                tokens = AuthTokens(accessToken = ACCESS_TOKEN, refreshToken = REFRESH_TOKEN),
                userId = USER_ID,
            ),
            result,
        )
        assertEquals(EMAIL, api.lastRegisterEmail)
        assertEquals(PASSWORD, api.lastRegisterPassword)
    }

    @Test
    fun loginMapsKnownErrorCodesToAuthError() = runTest {
        val cases = listOf(
            Triple(400, "INVALID_EMAIL", AuthError.INVALID_EMAIL),
            Triple(400, "PASSWORD_TOO_SHORT", AuthError.PASSWORD_TOO_SHORT),
            Triple(400, "PASSWORD_TOO_LONG", AuthError.PASSWORD_TOO_LONG),
            Triple(400, "INVALID_BODY", AuthError.INVALID_BODY),
            Triple(401, "INVALID_CREDENTIALS", AuthError.INVALID_CREDENTIALS),
            Triple(401, "INVALID_REFRESH_TOKEN", AuthError.INVALID_REFRESH_TOKEN),
            Triple(409, "USER_EXISTS", AuthError.USER_EXISTS),
        )

        cases.forEach { (httpCode, code, expected) ->
            api.loginException = errorResponse(httpCode, code)

            assertEquals(
                "HTTP $httpCode, code $code",
                AuthRepositoryResult.Failure(expected),
                repository.login(EMAIL, PASSWORD),
            )
        }
    }

    @Test
    fun registerMapsKnownErrorCodesToAuthError() = runTest {
        api.registerException = errorResponse(409, "USER_EXISTS")
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.USER_EXISTS),
            repository.register(EMAIL, PASSWORD),
        )

        api.registerException = errorResponse(400, "INVALID_EMAIL")
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.INVALID_EMAIL),
            repository.register(EMAIL, PASSWORD),
        )
    }

    @Test
    fun loginFallsBackToHttpCodeWhenErrorBodyIsUnreadable() = runTest {
        api.loginException = httpException(400, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.INVALID_BODY),
            repository.login(EMAIL, PASSWORD),
        )

        api.loginException = httpException(401, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.INVALID_CREDENTIALS),
            repository.login(EMAIL, PASSWORD),
        )

        api.loginException = httpException(409, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.USER_EXISTS),
            repository.login(EMAIL, PASSWORD),
        )
    }

    @Test
    fun registerFallsBackToHttpCodeWhenErrorBodyIsUnreadable() = runTest {
        api.registerException = httpException(400, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.INVALID_BODY),
            repository.register(EMAIL, PASSWORD),
        )

        api.registerException = httpException(409, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.USER_EXISTS),
            repository.register(EMAIL, PASSWORD),
        )

        api.registerException = httpException(401, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.UNKNOWN),
            repository.register(EMAIL, PASSWORD),
        )
    }

    @Test
    fun serverErrorsMapToServerRegardlessOfErrorBody() = runTest {
        api.loginException = errorResponse(500, "INVALID_EMAIL")
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.SERVER),
            repository.login(EMAIL, PASSWORD),
        )

        api.loginException = httpException(503, UNREADABLE_BODY)
        assertEquals(
            AuthRepositoryResult.Failure(AuthError.SERVER),
            repository.login(EMAIL, PASSWORD),
        )
    }

    @Test
    fun ioExceptionMapsToNetwork() = runTest {
        api.loginException = IOException("offline")

        assertEquals(
            AuthRepositoryResult.Failure(AuthError.NETWORK),
            repository.login(EMAIL, PASSWORD),
        )
    }

    @Test
    fun unexpectedExceptionMapsToUnknown() = runTest {
        api.loginException = IllegalStateException("unexpected")

        assertEquals(
            AuthRepositoryResult.Failure(AuthError.UNKNOWN),
            repository.login(EMAIL, PASSWORD),
        )
    }

    @Test
    fun blankTokensMapToUnknown() = runTest {
        listOf(
            AuthResponseDto(accessToken = "", refreshToken = REFRESH_TOKEN, userId = USER_ID),
            AuthResponseDto(accessToken = "   ", refreshToken = REFRESH_TOKEN, userId = USER_ID),
            AuthResponseDto(accessToken = ACCESS_TOKEN, refreshToken = "", userId = USER_ID),
            AuthResponseDto(accessToken = ACCESS_TOKEN, refreshToken = "   ", userId = USER_ID),
        ).forEach { response ->
            api.loginResponse = response

            assertEquals(
                AuthRepositoryResult.Failure(AuthError.UNKNOWN),
                repository.login(EMAIL, PASSWORD),
            )
        }
    }

    @Test
    fun nonPositiveUserIdMapsToUnknown() = runTest {
        listOf(0L, -1L).forEach { userId ->
            api.loginResponse = AuthResponseDto(
                accessToken = ACCESS_TOKEN,
                refreshToken = REFRESH_TOKEN,
                userId = userId,
            )

            assertEquals(
                AuthRepositoryResult.Failure(AuthError.UNKNOWN),
                repository.login(EMAIL, PASSWORD),
            )
        }
    }

    @Test
    fun missingUserIdMapsToUnknown() = runTest {
        val exception = assertThrows(SerializationException::class.java) {
            Json.decodeFromString<AuthResponseDto>(
                """{"access_token":"$ACCESS_TOKEN","refresh_token":"$REFRESH_TOKEN"}""",
            )
        }
        api.loginException = exception

        assertEquals(
            AuthRepositoryResult.Failure(AuthError.UNKNOWN),
            repository.login(EMAIL, PASSWORD),
        )
    }

    @Test
    fun recoverPasswordReturnsSuccess() = runTest {
        assertEquals(AuthResult.Success, repository.recoverPassword(EMAIL))
        assertEquals(EMAIL, api.lastRecoverEmail)
    }

    @Test
    fun recoverPasswordMapsErrors() = runTest {
        api.recoverException = errorResponse(400, "INVALID_EMAIL")
        assertEquals(AuthResult.Failure(AuthError.INVALID_EMAIL), repository.recoverPassword(EMAIL))

        api.recoverException = IOException("offline")
        assertEquals(AuthResult.Failure(AuthError.NETWORK), repository.recoverPassword(EMAIL))

        api.recoverException = errorResponse(503, "SERVICE_UNAVAILABLE")
        assertEquals(AuthResult.Failure(AuthError.SERVER), repository.recoverPassword(EMAIL))

        api.recoverException = IllegalStateException("unexpected")
        assertEquals(AuthResult.Failure(AuthError.UNKNOWN), repository.recoverPassword(EMAIL))
    }

    @Test
    fun loginRethrowsCancellation() = runTest {
        api.loginException = CancellationException("cancelled")

        val thrown = runCatching { repository.login(EMAIL, PASSWORD) }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    private fun errorResponse(httpCode: Int, code: String): HttpException = httpException(
        httpCode,
        """{"code":"$code","message":"error"}""",
    )

    private fun httpException(httpCode: Int, body: String): HttpException = HttpException(
        Response.error<Any>(
            httpCode,
            body.toResponseBody("application/json".toMediaType()),
        ),
    )

    private companion object {
        const val EMAIL = "user@example.com"
        const val PASSWORD = "password123"
        const val ACCESS_TOKEN = "access-token"
        const val REFRESH_TOKEN = "refresh-token"
        const val USER_ID = 7L
        const val UNREADABLE_BODY = "not a json"
    }
}

private class FakeAuthApiService : AuthApiService {
    var registerResponse = AuthResponseDto(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        userId = 1L,
    )
    var loginResponse = AuthResponseDto(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        userId = 1L,
    )
    var registerException: Throwable? = null
    var loginException: Throwable? = null
    var recoverException: Throwable? = null

    var lastRegisterEmail: String? = null
    var lastRegisterPassword: String? = null
    var lastLoginEmail: String? = null
    var lastLoginPassword: String? = null
    var lastRecoverEmail: String? = null

    override suspend fun register(body: CredentialsDto): AuthResponseDto {
        lastRegisterEmail = body.email
        lastRegisterPassword = body.password
        registerException?.let { throw it }
        return registerResponse
    }

    override suspend fun login(body: CredentialsDto): AuthResponseDto {
        lastLoginEmail = body.email
        lastLoginPassword = body.password
        loginException?.let { throw it }
        return loginResponse
    }

    override suspend fun refresh(body: RefreshRequestDto): TokenPairDto =
        throw UnsupportedOperationException("Not used in tests")

    override suspend fun recoverPassword(email: String) {
        lastRecoverEmail = email
        recoverException?.let { throw it }
    }
}
