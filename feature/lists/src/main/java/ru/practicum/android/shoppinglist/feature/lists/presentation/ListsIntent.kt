package ru.practicum.android.shoppinglist.feature.lists.presentation

import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList

sealed interface ListsIntent {
    data class OpenList(val listId: Long) : ListsIntent

    data object OpenSearch : ListsIntent
    data class ChangeSearchQuery(val query: String) : ListsIntent
    data object ClearSearch : ListsIntent
    data object CloseSearch : ListsIntent

    data object ToggleTheme : ListsIntent

    data object CreateList : ListsIntent
    data class ConfirmCreate(val title: String) : ListsIntent
    data class RenameList(val list: ShoppingList) : ListsIntent
    data class ConfirmRename(val title: String) : ListsIntent
    data class ChangeIcon(val list: ShoppingList) : ListsIntent
    data class SelectIcon(val icon: ListIcon) : ListsIntent
    data class CopyList(val list: ShoppingList) : ListsIntent
    data class DeleteList(val list: ShoppingList) : ListsIntent
    data object ConfirmDelete : ListsIntent
    data object DeleteAllLists : ListsIntent
    data object ConfirmDeleteAll : ListsIntent
    data object Logout : ListsIntent
    data object ConfirmLogout : ListsIntent
    data object DismissDialog : ListsIntent

    data object Retry : ListsIntent
}
