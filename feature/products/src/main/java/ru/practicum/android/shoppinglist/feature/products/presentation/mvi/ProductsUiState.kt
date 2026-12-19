package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode

sealed interface ProductsUiState {
    data object Loading : ProductsUiState
    data class Empty(val sortMode: SortMode) : ProductsUiState
    data class Content(
        val items: List<Product>,
        val sortMode: SortMode,
    ) : ProductsUiState

    data object Error : ProductsUiState
}
