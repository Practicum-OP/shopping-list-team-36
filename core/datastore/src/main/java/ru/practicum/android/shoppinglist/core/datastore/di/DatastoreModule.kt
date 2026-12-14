package ru.practicum.android.shoppinglist.core.datastore.di

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.datastore.data.SettingsDataStore

val datastoreModule = module {
    single {
        PreferenceDataStoreFactory.create {
            androidContext().preferencesDataStoreFile("settings")
        }
    }
    single { SettingsDataStore(get()) }
}
