package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode

internal sealed interface ProductsEffect {
    data class AddProduct(
        val version: Long,
        val listId: Long,
        val name: String,
        val quantity: Double,
        val unit: MeasureUnit?,
    ) : ProductsEffect

    data class UpdateProduct(
        val version: Long,
        val product: Product,
    ) : ProductsEffect

    data class SetBought(
        val productId: Long,
        val value: Boolean,
        val previousValue: Boolean,
        val operationId: Long,
    ) : ProductsEffect

    data class SetSortMode(
        val listId: Long,
        val sortMode: SortMode,
        val previousPendingSortMode: SortMode?,
        val operationId: Long,
    ) : ProductsEffect

    data class UpdateOrder(
        val listId: Long,
        val productIds: List<Long>,
        val previousProducts: List<Product>?,
        val operationId: Long,
    ) : ProductsEffect

    data class DeleteProduct(val productId: Long) : ProductsEffect
    data class DeleteAllProducts(val listId: Long) : ProductsEffect
    data class DeleteBoughtProducts(val listId: Long) : ProductsEffect
    data object ShowError : ProductsEffect
    data object ShowValidationError : ProductsEffect
}
