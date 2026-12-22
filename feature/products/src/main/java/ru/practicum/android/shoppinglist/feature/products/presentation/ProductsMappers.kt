package ru.practicum.android.shoppinglist.feature.products.presentation

import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode
import java.text.Collator
import java.util.Locale

internal fun Product.toProductCardUi(quantityFormatter: ProductsQuantityFormatter): ProductCardUi =
    ProductCardUi(
        id = id,
        name = name,
        quantity = quantityFormatter.format(quantity, unit),
        isBought = isBought,
    )

internal fun List<Product>.sortedFor(sortMode: SortMode): List<Product> =
    when (sortMode) {
        SortMode.ALPHABET -> {
            val collator = Collator.getInstance(Locale.forLanguageTag("ru")).apply {
                strength = Collator.SECONDARY
            }
            sortedWith(
                compareBy<Product> { collator.getCollationKey(it.name) }
                    .thenBy { it.position }
                    .thenBy { it.id },
            )
        }

        SortMode.MANUAL -> sortedWith(
            compareBy<Product> { it.position }
                .thenBy { it.id },
        )
    }
