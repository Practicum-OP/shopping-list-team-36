package ru.practicum.android.shoppinglist.core.model

data class Product(
    val id: Long,
    val listId: Long,
    val name: String,
    val quantity: Double,
    val unit: MeasureUnit?,
    val isBought: Boolean,
    val position: Int,
)
