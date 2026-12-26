package ru.practicum.android.shoppinglist.core.database.di

import androidx.room.Room
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.cleaner.UserDataCleaner
import ru.practicum.android.shoppinglist.core.database.cleaner.UserDataCleanerImpl

val databaseModule = module {
    single {
        Room.databaseBuilder(androidContext(), AppDatabase::class.java, "shopping_list.db").build()
    }
    single { get<AppDatabase>().listDao() }
    single { get<AppDatabase>().productDao() }
    single { get<AppDatabase>().itemNameDao() }
    single<UserDataCleaner> { UserDataCleanerImpl(get()) }
}
