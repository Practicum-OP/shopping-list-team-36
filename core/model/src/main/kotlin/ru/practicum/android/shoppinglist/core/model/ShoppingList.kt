package ru.practicum.android.shoppinglist.core.model

data class ShoppingList(
    val id: Long,
    val title: String,
    val icon: ListIcon,
    val sortMode: SortMode,
)
