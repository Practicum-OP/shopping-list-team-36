package ru.practicum.android.shoppinglist.core.auth.di

import org.koin.core.qualifier.named

object AuthQualifiers {
    /** `datastoreModule` уже отдаёт `DataStore<Preferences>` без квалификатора. */
    val authDataStore = named("authDataStore")

    /** Без токена и refresh: регистрация, вход, refresh, восстановление. Создаёт `networkModule`. */
    val baseRetrofit = named("baseRetrofit")

    /** С токеном и refresh по 401. Создаёт `networkModule`. */
    val authorizedRetrofit = named("authorizedRetrofit")
}
