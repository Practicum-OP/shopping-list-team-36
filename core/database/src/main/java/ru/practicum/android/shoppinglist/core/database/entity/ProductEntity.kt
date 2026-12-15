package ru.practicum.android.shoppinglist.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.practicum.android.shoppinglist.core.model.MeasureUnit

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = ListEntity::class,
            parentColumns = ["id"],
            childColumns = ["list_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("list_id")],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "list_id")
    val listId: Long,
    val name: String,
    val quantity: Double,
    val unit: MeasureUnit?,
    @ColumnInfo(name = "is_bought")
    val isBought: Boolean,
    val position: Int,
)
