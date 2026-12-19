package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductDraft

sealed interface ProductsIntent {
    sealed interface Form : ProductsIntent {
        data object AddClick : Form
        data class EditItem(val productId: Long) : Form
        data object Save : Form
        data class ChangeDraft(val draft: ProductDraft) : Form
        data object DismissForm : Form
    }

    sealed interface List : ProductsIntent {
        data class ToggleBought(val productId: Long) : List
        data class SortModeChange(val sortMode: SortMode) : List
        data class Move(val from: Int, val to: Int) : List
    }

    sealed interface Overlay : ProductsIntent {
        data object MenuClick : Overlay
        data object DismissMenu : Overlay
        data object DeleteAll : Overlay
        data object DeleteBought : Overlay
        data object ConfirmDelete : Overlay
        data object DismissDialog : Overlay
        data class DeleteItem(val productId: Long) : Overlay
    }
}
