package ru.practicum.android.shoppinglist.core.network.di

import kotlinx.serialization.json.Json
import org.koin.core.qualifier.named
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.auth.data.refresh.TokenAuthenticator
import ru.practicum.android.shoppinglist.core.auth.di.AuthQualifiers
import ru.practicum.android.shoppinglist.core.network.BuildConfig
import ru.practicum.android.shoppinglist.core.network.client.authorizedClient
import ru.practicum.android.shoppinglist.core.network.client.baseClient
import ru.practicum.android.shoppinglist.core.network.client.debugInterceptors
import ru.practicum.android.shoppinglist.core.network.client.retrofit
import ru.practicum.android.shoppinglist.core.network.interceptor.AuthInterceptor

/** Слеш в конце обязателен, а пути ручек - без слеша в начале: иначе Retrofit отбросит /functions/v1/. */
internal const val BASE_URL = "https://faiwlkhyssrgofauzegs.supabase.co/functions/v1/"

internal val baseUrlQualifier = named("baseUrl")
private val baseClientQualifier = named("baseClient")
private val authorizedClientQualifier = named("authorizedClient")

val networkModule = module {
    single(baseUrlQualifier) { BASE_URL }
    single { Json { ignoreUnknownKeys = true } }

    single(baseClientQualifier) { baseClient(debugInterceptors(BuildConfig.DEBUG)) }
    single(authorizedClientQualifier) {
        authorizedClient(
            baseClient = get(baseClientQualifier),
            authInterceptor = AuthInterceptor(inject()),
            authenticator = get<TokenAuthenticator>(),
        )
    }

    single(AuthQualifiers.baseRetrofit) {
        retrofit(baseUrl = get(baseUrlQualifier), client = get(baseClientQualifier), json = get())
    }
    single(AuthQualifiers.authorizedRetrofit) {
        retrofit(baseUrl = get(baseUrlQualifier), client = get(authorizedClientQualifier), json = get())
    }
}
