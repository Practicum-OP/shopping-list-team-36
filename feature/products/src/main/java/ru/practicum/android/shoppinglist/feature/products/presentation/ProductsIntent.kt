package ru.practicum.android.shoppinglist.feature.products.presentation

import ru.practicum.android.shoppinglist.core.model.SortMode

sealed interface ProductsIntent {
    data object Retry : ProductsIntent

    sealed interface Form : ProductsIntent {
        data object AddClick : Form
        data class EditItem(val productId: Long) : Form
        data object Save : Form
        data class ChangeDraft(val draft: ProductDraft) : Form
        data object DismissForm : Form
    }

    sealed interface ListAction : ProductsIntent {
        data class ToggleBought(val productId: Long) : ListAction
        data class SortModeChange(val sortMode: SortMode) : ListAction

        /** Перемещение товара; отправляется один раз на drop, а не на каждом шаге перетаскивания. */
        data class Move(val from: Int, val to: Int) : ListAction
    }

    sealed interface Overlay : ProductsIntent {
        data object MenuClick : Overlay
        data object DismissMenu : Overlay
        data object DeleteAll : Overlay
        data object DeleteBought : Overlay
        data object ConfirmDelete : Overlay
        data object DismissDialog : Overlay
        data class DeleteItem(val productId: Long, val productName: String) : Overlay {
            constructor(product: ProductCardUi) : this(product.id, product.name)
        }
    }
}

sealed interface ProductsEvent {
    data object ShowError : ProductsEvent
}
