package ru.practicum.android.shoppinglist.feature.lists.presentation

import ru.practicum.android.shoppinglist.core.model.ShoppingList

sealed interface ListsDialog {
    data object Create : ListsDialog
    data class Rename(val list: ShoppingList) : ListsDialog
    data class IconSheet(val list: ShoppingList) : ListsDialog
    data class Delete(val list: ShoppingList) : ListsDialog
    data object DeleteAll : ListsDialog
}
