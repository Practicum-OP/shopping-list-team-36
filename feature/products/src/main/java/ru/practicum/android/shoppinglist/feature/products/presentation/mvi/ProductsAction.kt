package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode

internal sealed interface ProductsAction {
    sealed interface Ui : ProductsAction {
        val intent: ProductsIntent
        data class Intent(override val intent: ProductsIntent) : Ui
    }

    sealed interface Data : ProductsAction {
        data class ListLoaded(val value: ShoppingList?) : Data
        data class ProductsLoaded(val value: List<Product>) : Data
        data object LoadFailed : Data
    }

    sealed interface Result : ProductsAction {
        data class SaveFinished(
            val version: Long,
            val success: Boolean,
        ) : Result

        data class OperationFailed(
            val operation: ProductOperation,
        ) : Result
    }
}

internal sealed interface ProductOperation {
    data class ToggleBought(
        val productId: Long,
        val previousValue: Boolean,
        val operationId: Long,
    ) : ProductOperation

    data class SortModeChange(
        val previousPendingSortMode: SortMode?,
        val operationId: Long,
    ) : ProductOperation

    data class Move(
        val previousProducts: List<Product>?,
        val operationId: Long,
    ) : ProductOperation

    data object Delete : ProductOperation
    data object Save : ProductOperation
}
