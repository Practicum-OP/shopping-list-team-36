package ru.practicum.android.shoppinglist.core.auth.di

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.auth.data.refresh.AuthManager
import ru.practicum.android.shoppinglist.core.auth.data.refresh.TokenAuthenticator
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthSessionInteractorImpl
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthStateHolder
import ru.practicum.android.shoppinglist.core.auth.data.storage.AuthDataStore
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor

val authCoreModule = module {
    single(AuthQualifiers.authDataStore) {
        PreferenceDataStoreFactory.create(
            // Без замены повреждённого файла новый вход не смог бы записать токены
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { androidContext().preferencesDataStoreFile("auth") },
        )
    }
    single { AuthDataStore(get(AuthQualifiers.authDataStore)) }
    single {
        AuthStateHolder(
            storage = get(),
            userDataCleaner = get(),
            scope = processScope(),
        )
    }
    single<AuthSessionInteractor> { AuthSessionInteractorImpl(get()) }
    single {
        AuthManager(
            authApi = get(),
            stateHolder = get(),
            scope = processScope(),
        )
    }
    single { TokenAuthenticator(get()) }
}

/** Живёт столько же, сколько процесс. */
private fun processScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)
