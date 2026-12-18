package ru.practicum.android.shoppinglist.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.practicum.android.shoppinglist.core.database.dao.ItemNameDao
import ru.practicum.android.shoppinglist.core.database.dao.ListDao
import ru.practicum.android.shoppinglist.core.database.dao.ProductDao
import ru.practicum.android.shoppinglist.core.database.entity.ItemNameEntity
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity

@Database(
    entities = [ListEntity::class, ProductEntity::class, ItemNameEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listDao(): ListDao
    abstract fun productDao(): ProductDao
    abstract fun itemNameDao(): ItemNameDao
}
