package ru.practicum.android.shoppinglist.feature.products.presentation

import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode

internal fun Product.toProductCardUi(quantityFormatter: ProductsQuantityFormatter): ProductCardUi =
    ProductCardUi(
        id = id,
        name = name,
        quantity = quantityFormatter.format(quantity, unit),
        isBought = isBought,
    )

internal fun List<Product>.sortedFor(sortMode: SortMode): List<Product> =
    when (sortMode) {
        SortMode.ALPHABET -> sortedWith(
            compareBy<Product> { it.name.lowercase() }
                .thenBy { it.position }
                .thenBy { it.id },
        )

        SortMode.MANUAL -> sortedWith(
            compareBy<Product> { it.position }
                .thenBy { it.id },
        )
    }
