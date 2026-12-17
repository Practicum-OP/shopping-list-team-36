package ru.practicum.android.shoppinglist.feature.lists.presentation

import ru.practicum.android.shoppinglist.core.model.ShoppingList

sealed interface ListsUiState {
    data object Loading : ListsUiState
    data object Empty : ListsUiState
    data class Content(val lists: List<ShoppingList>) : ListsUiState
    data class Search(val query: String, val results: List<ShoppingList>) : ListsUiState
    data class EmptySearch(val query: String) : ListsUiState
    data object Error : ListsUiState
}
