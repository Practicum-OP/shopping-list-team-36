package ru.practicum.android.shoppinglist.feature.products.domain.interactor

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode

interface ProductsInteractor {
    fun observeList(listId: Long): Flow<ShoppingList?>
    fun observeProducts(listId: Long): Flow<List<Product>>
    /**
     * Добавляет товар в конец списка, обрезая имя по краям.
     * Возвращает id или null, если имя пустое/из пробелов, количество
     * не положительное или не конечное (NaN, Infinity), либо список с [listId]
     * не найден — товар не сохраняется.
     */
    suspend fun addProduct(listId: Long, name: String, quantity: Double, unit: MeasureUnit?): Long?

    /**
     * Сохраняет изменения товара, обрезая имя по краям.
     * Возвращает false, если имя пустое/из пробелов, количество не положительное
     * или не конечное (NaN, Infinity), либо товар не найден — изменения не сохраняются.
     */
    suspend fun updateProduct(product: Product): Boolean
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
