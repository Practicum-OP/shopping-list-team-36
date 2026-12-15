package ru.practicum.android.shoppinglist.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.SortMode

@Entity(tableName = "lists")
data class ListEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val icon: ListIcon,
    @ColumnInfo(name = "sort_mode")
    val sortMode: SortMode,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
