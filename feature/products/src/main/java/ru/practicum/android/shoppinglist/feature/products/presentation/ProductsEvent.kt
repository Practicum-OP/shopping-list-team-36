package ru.practicum.android.shoppinglist.feature.products.presentation

sealed interface ProductsEvent {
    data object ShowError : ProductsEvent
}
