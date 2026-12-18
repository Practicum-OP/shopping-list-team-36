package ru.practicum.android.shoppinglist.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Имя товара для подсказок при вводе. Накапливается из добавленных товаров. */
@Entity(tableName = "item_names")
data class ItemNameEntity(
    @PrimaryKey
    val name: String,
)
