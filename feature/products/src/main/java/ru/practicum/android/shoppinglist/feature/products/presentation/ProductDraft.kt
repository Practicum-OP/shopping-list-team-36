package ru.practicum.android.shoppinglist.feature.products.presentation

import kotlinx.serialization.Serializable
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import java.math.BigDecimal

@Serializable
data class ProductDraft(
    val name: String = "",
    val quantity: String = "1",
    val unit: MeasureUnit? = null,
) {
    companion object {
        fun from(product: Product): ProductDraft = ProductDraft(
            name = product.name,
            quantity = BigDecimal.valueOf(product.quantity)
                .stripTrailingZeros()
                .toPlainString(),
            unit = product.unit,
        )
    }
}

internal fun ProductDraft.parseQuantity(): Double? {
    val value = quantity.trim().replace(',', '.')
    if (value.isEmpty()) return 1.0
    return value.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}
