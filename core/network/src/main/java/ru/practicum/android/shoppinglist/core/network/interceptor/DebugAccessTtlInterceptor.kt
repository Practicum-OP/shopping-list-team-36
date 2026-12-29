package ru.practicum.android.shoppinglist.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Задаёт срок жизни access-токенов новой сессии. Только для debug-сборки.
 * Чтобы проверить refresh без ожидания 15 минут, уменьшите [ttlSeconds] и войдите заново.
 */
internal class DebugAccessTtlInterceptor(private val ttlSeconds: Int = TTL_SECONDS) : Interceptor {

    init {
        require(ttlSeconds in MIN_TTL_SECONDS..MAX_TTL_SECONDS)
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        if (SESSION_PATHS.none(path::endsWith)) return chain.proceed(request)
        return chain.proceed(
            request.newBuilder()
                .header("X-Debug-Access-Ttl", ttlSeconds.toString())
                .build(),
        )
    }

    private companion object {
        const val MIN_TTL_SECONDS = 5
        const val MAX_TTL_SECONDS = 900

        /** Как у стенда по умолчанию: 15 минут. */
        const val TTL_SECONDS = 900
        val SESSION_PATHS = listOf("/auth/registration", "/auth/login")
    }
}
