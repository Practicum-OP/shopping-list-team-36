package ru.practicum.android.shoppinglist.feature.auth.domain.interactor

import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthRepositoryResult
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.repository.AuthRepository

internal class AuthInteractorImpl(
    private val repository: AuthRepository,
    private val sessionInteractor: AuthSessionInteractor,
) : AuthInteractor {

    override suspend fun login(email: String, password: String): AuthResult =
        completeAuthentication(repository.login(email.trim(), password))

    override suspend fun register(email: String, password: String): AuthResult =
        completeAuthentication(repository.register(email.trim(), password))

    override suspend fun recoverPassword(email: String): AuthResult =
        when (val error = repository.recoverPassword(email.trim())) {
            null -> AuthResult.Success
            else -> AuthResult.Failure(error)
        }

    private suspend fun completeAuthentication(result: AuthRepositoryResult): AuthResult =
        when (result) {
            is AuthRepositoryResult.Success -> {
                sessionInteractor.onLoginSuccess(result.tokens, result.userId)
                AuthResult.Success
            }

            is AuthRepositoryResult.Failure -> AuthResult.Failure(result.error)
        }
}
