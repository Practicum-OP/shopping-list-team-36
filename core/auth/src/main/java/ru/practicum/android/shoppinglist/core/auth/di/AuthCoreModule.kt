package ru.practicum.android.shoppinglist.core.auth.di

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.auth.data.storage.AuthDataStore

val authCoreModule = module {
    single(AuthQualifiers.authDataStore) {
        PreferenceDataStoreFactory.create(
            // Без замены повреждённого файла новый вход не смог бы записать токены
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { androidContext().preferencesDataStoreFile("auth") },
        )
    }
    single { AuthDataStore(get(AuthQualifiers.authDataStore)) }
}
