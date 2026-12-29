package ru.practicum.android.shoppinglist.feature.auth.presentation

import kotlinx.coroutines.CompletableDeferred
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.interactor.AuthInteractor

/**
 * Общий фейк интерактора авторизации для тестов ViewModel.
 *
 * Для каждого метода можно настроить результат, задержку через [CompletableDeferred] и исключение.
 */
internal class FakeAuthInteractor : AuthInteractor {

    var loginResult: AuthResult = AuthResult.Success
    var loginGate: CompletableDeferred<AuthResult>? = null
    var loginError: Throwable? = null
    var loginCalls = 0
    val loginRequests = mutableListOf<Pair<String, String>>()

    var registerResult: AuthResult = AuthResult.Success
    var registerGate: CompletableDeferred<AuthResult>? = null
    var registerError: Throwable? = null
    var registerCalls = 0
    val registerRequests = mutableListOf<Pair<String, String>>()

    var recoverPasswordResult: AuthResult = AuthResult.Success
    var recoverPasswordGate: CompletableDeferred<AuthResult>? = null
    var recoverPasswordError: Throwable? = null
    var recoverPasswordCalls = 0
    val recoverPasswordRequests = mutableListOf<String>()

    override suspend fun login(email: String, password: String): AuthResult {
        loginCalls++
        loginRequests += email to password
        loginError?.let { throw it }
        return loginGate?.await() ?: loginResult
    }

    override suspend fun register(email: String, password: String): AuthResult {
        registerCalls++
        registerRequests += email to password
        registerError?.let { throw it }
        return registerGate?.await() ?: registerResult
    }

    override suspend fun recoverPassword(email: String): AuthResult {
        recoverPasswordCalls++
        recoverPasswordRequests += email
        recoverPasswordError?.let { throw it }
        return recoverPasswordGate?.await() ?: recoverPasswordResult
    }
}
