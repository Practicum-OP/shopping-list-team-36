package ru.practicum.android.shoppinglist.core.auth.di

import org.koin.core.qualifier.named

object AuthQualifiers {
    /** `datastoreModule` уже отдаёт `DataStore<Preferences>` без квалификатора. */
    val authDataStore = named("authDataStore")
}
