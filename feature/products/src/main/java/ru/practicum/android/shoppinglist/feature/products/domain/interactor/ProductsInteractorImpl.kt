package ru.practicum.android.shoppinglist.feature.products.domain.interactor

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.domain.repository.ProductsRepository

internal class ProductsInteractorImpl(
    private val repository: ProductsRepository,
) : ProductsInteractor {

    override fun observeList(listId: Long): Flow<ShoppingList?> = repository.observeList(listId)

    override fun observeProducts(listId: Long): Flow<List<Product>> = repository.observeProducts(listId)

    override suspend fun addProduct(
        listId: Long,
        name: String,
        quantity: Double,
        unit: MeasureUnit?,
    ): Long? {
        val input = validateInput(name, quantity) ?: return null
        return repository.addProduct(listId, input.name, input.quantity, unit)
    }

    override suspend fun updateProduct(product: Product): Boolean {
        val input = validateInput(product.name, product.quantity) ?: return false
        return repository.updateProduct(
            id = product.id,
            name = input.name,
            quantity = input.quantity,
            unit = product.unit,
        )
    }


    override suspend fun setBought(productId: Long, isBought: Boolean) {
        repository.setBought(productId, isBought)
    }

    override suspend fun deleteProduct(productId: Long) {
        repository.deleteProduct(productId)
    }

    override suspend fun deleteAllProducts(listId: Long) {
        repository.deleteAllProducts(listId)
    }

    override suspend fun deleteBoughtProducts(listId: Long) {
        repository.deleteBoughtProducts(listId)
    }

    override suspend fun setSortMode(listId: Long, sortMode: SortMode) {
        repository.setSortMode(listId, sortMode)
    }

    override suspend fun updateOrder(listId: Long, productIds: List<Long>) {
        repository.updateOrder(listId, productIds)
    }
}

/**
 * Проверяет имя и количество и возвращает нормализованные значения.
 * null — имя пустое/из пробелов либо количество не положительное или не конечное.
 */
private fun validateInput(name: String, quantity: Double): ProductInput? {
    val trimmedName = name.trim()
    val isValid = trimmedName.isNotEmpty() && quantity.isFinite() && quantity > 0
    return if (isValid) ProductInput(trimmedName, quantity) else null
}

private data class ProductInput(val name: String, val quantity: Double)
