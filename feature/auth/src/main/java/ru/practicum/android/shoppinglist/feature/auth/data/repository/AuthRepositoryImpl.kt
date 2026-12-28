package ru.practicum.android.shoppinglist.feature.auth.data.repository

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.AuthResponseDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.CredentialsDto
import ru.practicum.android.shoppinglist.core.auth.data.dto.ErrorDto
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthRepositoryResult
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.repository.AuthRepository

internal class AuthRepositoryImpl(
    private val authApi: AuthApiService,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AuthRepository {

    override suspend fun register(email: String, password: String): AuthRepositoryResult =
        requestSession(isLogin = false) {
            authApi.register(CredentialsDto(email = email, password = password))
        }

    override suspend fun login(email: String, password: String): AuthRepositoryResult =
        requestSession(isLogin = true) {
            authApi.login(CredentialsDto(email = email, password = password))
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun recoverPassword(email: String): AuthResult =
        try {
            authApi.recoverPassword(email)
            AuthResult.Success
        } catch (exception: HttpException) {
            AuthResult.Failure(exception.toAuthError(isLogin = false))
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: IOException) {
            AuthResult.Failure(AuthError.NETWORK)
        } catch (_: Exception) {
            AuthResult.Failure(AuthError.UNKNOWN)
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun requestSession(
        isLogin: Boolean,
        request: suspend () -> AuthResponseDto,
    ): AuthRepositoryResult =
        try {
            request().toRepositoryResult()
        } catch (exception: HttpException) {
            AuthRepositoryResult.Failure(exception.toAuthError(isLogin))
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: IOException) {
            AuthRepositoryResult.Failure(AuthError.NETWORK)
        } catch (_: Exception) {
            AuthRepositoryResult.Failure(AuthError.UNKNOWN)
        }

    private fun AuthResponseDto.toRepositoryResult(): AuthRepositoryResult {
        if (accessToken.isBlank() || refreshToken.isBlank() || userId <= 0) {
            return AuthRepositoryResult.Failure(AuthError.UNKNOWN)
        }
        return AuthRepositoryResult.Success(
            tokens = AuthTokens(accessToken = accessToken, refreshToken = refreshToken),
            userId = userId,
        )
    }

    private fun HttpException.toAuthError(isLogin: Boolean): AuthError {
        val httpCode = code()
        return when {
            httpCode >= SERVER_ERROR_CODE -> AuthError.SERVER
            else -> parsedErrorCode()?.toAuthErrorOrNull() ?: when (httpCode) {
                BAD_REQUEST_CODE -> AuthError.INVALID_BODY
                UNAUTHORIZED_CODE -> if (isLogin) AuthError.INVALID_CREDENTIALS else AuthError.UNKNOWN
                CONFLICT_CODE -> AuthError.USER_EXISTS
                else -> AuthError.UNKNOWN
            }
        }
    }

    private fun HttpException.parsedErrorCode(): String? =
        runCatching {
            response()?.errorBody()?.string()?.let { body ->
                json.decodeFromString<ErrorDto>(body).code
            }
        }.getOrNull()

    private fun String.toAuthErrorOrNull(): AuthError? = when (this) {
        "INVALID_EMAIL" -> AuthError.INVALID_EMAIL
        "PASSWORD_TOO_SHORT" -> AuthError.PASSWORD_TOO_SHORT
        "PASSWORD_TOO_LONG" -> AuthError.PASSWORD_TOO_LONG
        "INVALID_BODY" -> AuthError.INVALID_BODY
        "INVALID_CREDENTIALS" -> AuthError.INVALID_CREDENTIALS
        "INVALID_REFRESH_TOKEN" -> AuthError.INVALID_REFRESH_TOKEN
        "USER_EXISTS" -> AuthError.USER_EXISTS
        else -> null
    }

    private companion object {
        const val SERVER_ERROR_CODE = 500
        const val BAD_REQUEST_CODE = 400
        const val UNAUTHORIZED_CODE = 401
        const val CONFLICT_CODE = 409
    }
}
