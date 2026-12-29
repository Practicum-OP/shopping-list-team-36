package ru.practicum.android.shoppinglist.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import ru.practicum.android.shoppinglist.core.auth.data.refresh.AuthManager

/** Добавляет access-токен. Без сессии запрос уходит без заголовка. */
internal class AuthInterceptor(authManager: Lazy<AuthManager>) : Interceptor {

    private val authManager by authManager

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = authManager.currentAccessToken() ?: return chain.proceed(chain.request())
        return chain.proceed(
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build(),
        )
    }
}
