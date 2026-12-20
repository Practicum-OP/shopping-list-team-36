package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.compose.runtime.Immutable

/**
 * Готовые к отображению данные карточки товара.
 *
 * Количество приходит уже отформатированным, чтобы не создавать
 * форматтер заново на каждом recomposition.
 */
@Immutable
data class ProductCardUi(
    val id: Long,
    val name: String,
    val quantity: String?,
    val isBought: Boolean,
)
