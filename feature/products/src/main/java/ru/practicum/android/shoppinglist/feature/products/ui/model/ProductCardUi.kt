package ru.practicum.android.shoppinglist.feature.products.ui.model

import androidx.compose.runtime.Immutable

/**
 * Готовые к отображению данные карточки товара.
 *
 * Количество приходит уже отформатированным, чтобы не создавать
 * форматтер заново на каждом recomposition.
 */
@Immutable
internal data class ProductCardUi(
    val id: Long,
    val name: String,
    val quantity: String?,
    val isBought: Boolean,
)
