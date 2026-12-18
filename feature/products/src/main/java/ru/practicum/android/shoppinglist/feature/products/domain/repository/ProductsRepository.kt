package ru.practicum.android.shoppinglist.feature.products.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode

interface ProductsRepository {
    fun observeList(listId: Long): Flow<ShoppingList?>
    fun observeProducts(listId: Long): Flow<List<Product>>
    /** Возвращает id или null, если список с [listId] не найден — товар и подсказка не сохраняются. */
    suspend fun addProduct(listId: Long, name: String, quantity: Double, unit: MeasureUnit?): Long?
    suspend fun updateProduct(product: Product): Boolean
    suspend fun setBought(productId: Long, isBought: Boolean)
    suspend fun deleteProduct(productId: Long)
    suspend fun deleteAllProducts(listId: Long)
    suspend fun deleteBoughtProducts(listId: Long)
    suspend fun setSortMode(listId: Long, sortMode: SortMode)
    suspend fun updateOrder(listId: Long, productIds: List<Long>)
}
