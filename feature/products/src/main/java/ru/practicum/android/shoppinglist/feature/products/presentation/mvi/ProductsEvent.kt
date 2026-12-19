package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

sealed interface ProductsEvent {
    data object ShowError : ProductsEvent
    data object ShowValidationError : ProductsEvent
}
