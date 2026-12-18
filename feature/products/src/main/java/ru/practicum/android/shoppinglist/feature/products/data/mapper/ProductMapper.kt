package ru.practicum.android.shoppinglist.feature.products.data.mapper

import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList

internal fun ProductEntity.toDomain(): Product = Product(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    isBought = isBought,
    position = position,
)

internal fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    isBought = isBought,
    position = position,
)

internal fun ListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    title = title,
    icon = icon,
    sortMode = sortMode,
)
