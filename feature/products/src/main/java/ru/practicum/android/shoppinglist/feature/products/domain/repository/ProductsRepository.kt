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
    /**
     * Сохраняет имя, количество и единицу товара с [id], не меняя список, позицию
     * и отметку «куплено».
     *
     * Возвращает false, если товар с [id] не найден — изменения и подсказка не сохраняются.
     * Имя и количество здесь не проверяются: валидацию выполняет интерактор.
     */
    suspend fun updateProduct(id: Long, name: String, quantity: Double, unit: MeasureUnit?): Boolean
    suspend fun setBought(productId: Long, isBought: Boolean)
    suspend fun deleteProduct(productId: Long)
    suspend fun deleteAllProducts(listId: Long)
    suspend fun deleteBoughtProducts(listId: Long)
    suspend fun setSortMode(listId: Long, sortMode: SortMode)

    /**
     * Задаёт ручной порядок товаров списка: товар с `productIds[i]` получает позицию `i`.
     *
     * [productIds] должен содержать полный упорядоченный список id всех товаров списка,
     * включая купленные, без дублей. Если список неполный, позиции не переданных товаров
     * не меняются и могут совпасть с новыми — порядок станет неоднозначным.
     */
    suspend fun updateOrder(listId: Long, productIds: List<Long>)
}
