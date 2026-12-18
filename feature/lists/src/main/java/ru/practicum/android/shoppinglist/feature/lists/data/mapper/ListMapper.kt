package ru.practicum.android.shoppinglist.feature.lists.data.mapper

import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.model.ShoppingList

internal fun ListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    title = title,
    icon = icon,
    sortMode = sortMode,
)
