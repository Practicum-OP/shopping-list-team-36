package ru.practicum.android.shoppinglist.feature.lists.presentation

sealed interface ListsEvent {
    data class OpenList(val listId: Long) : ListsEvent
    data object Logout : ListsEvent
    data object ShowError : ListsEvent
}
