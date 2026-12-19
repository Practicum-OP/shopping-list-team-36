package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

import ru.practicum.android.shoppinglist.feature.products.presentation.DeleteDialogState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState

/**
 * Единственное состояние экрана товаров.
 *
 * Содержит состояние списка и все оверлеи, чтобы UI получал согласованный
 * снимок экрана из одного StateFlow.
 */
data class ProductsScreenState(
    val listState: ProductsUiState = ProductsUiState.Loading,
    val form: ProductFormState = ProductFormState.Closed,
    val isMenuOpen: Boolean = false,
    val dialog: DeleteDialogState = DeleteDialogState.None,
)
