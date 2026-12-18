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
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || !quantity.isFinite() || quantity <= 0) return null
        return repository.addProduct(listId, trimmedName, quantity, unit)
    }

    override suspend fun updateProduct(product: Product): Boolean {
        val trimmedName = product.name.trim()
        val isValid = trimmedName.isNotEmpty() && product.quantity.isFinite() && product.quantity > 0
        return isValid && repository.updateProduct(product.copy(name = trimmedName))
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
