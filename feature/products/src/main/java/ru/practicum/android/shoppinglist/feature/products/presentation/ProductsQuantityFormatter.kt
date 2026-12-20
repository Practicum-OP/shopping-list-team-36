package ru.practicum.android.shoppinglist.feature.products.presentation

import ru.practicum.android.shoppinglist.core.designsystem.format.formatQuantity
import ru.practicum.android.shoppinglist.core.model.MeasureUnit

class ProductsQuantityFormatter(private val unitLabel: (MeasureUnit) -> String) {
    fun format(quantity: Double, unit: MeasureUnit?): String? =
        formatQuantity(quantity, unit?.let(unitLabel))
}
