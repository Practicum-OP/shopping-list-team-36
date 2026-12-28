package ru.practicum.android.shoppinglist.core.database.cleaner

import androidx.room.withTransaction
import ru.practicum.android.shoppinglist.core.database.AppDatabase

internal class UserDataCleanerImpl(
    private val database: AppDatabase,
) : UserDataCleaner {

    override suspend fun clearUserData() {
        database.withTransaction {
            // Товары удаляются каскадом по внешнему ключу на списки
            database.listDao().deleteAll()
            database.itemNameDao().deleteAll()
        }
    }
}
