package ru.practicum.android.shoppinglist.core.network.client

import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.practicum.android.shoppinglist.core.network.interceptor.DebugAccessTtlInterceptor
import java.util.concurrent.TimeUnit

private const val CONNECT_TIMEOUT_SECONDS = 10L
private const val READ_WRITE_TIMEOUT_SECONDS = 15L
private const val CALL_TIMEOUT_SECONDS = 30L

/** Для ручек авторизации: без токена и без refresh, иначе refresh вызвал бы сам себя. */
internal fun baseClient(debugInterceptors: List<Interceptor>): OkHttpClient =
    OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(READ_WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .apply { debugInterceptors.forEach(::addInterceptor) }
        .build()

/** Для запросов с токеном: добавляет его и обновляет по 401. */
internal fun authorizedClient(
    baseClient: OkHttpClient,
    authInterceptor: Interceptor,
    authenticator: Authenticator,
): OkHttpClient =
    baseClient.newBuilder()
        // Свой Dispatcher обязателен: пока идёт refresh, запросы держат потоки,
        // и в общем Dispatcher для самого refresh не осталось бы места
        .dispatcher(Dispatcher())
        .addInterceptor(authInterceptor)
        .authenticator(authenticator)
        .build()

internal fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

/** В release пусто: ни логов, ни отладочных заголовков. */
internal fun debugInterceptors(
    isDebug: Boolean,
    logger: HttpLoggingInterceptor.Logger = HttpLoggingInterceptor.Logger.DEFAULT,
): List<Interceptor> {
    if (!isDebug) return emptyList()
    val logging = HttpLoggingInterceptor(logger).apply {
        // Не BODY: в телах пароли и токены
        level = HttpLoggingInterceptor.Level.HEADERS
        redactHeader("Authorization")
        redactHeader("email")
    }
    return listOf(DebugAccessTtlInterceptor(), logging)
}
