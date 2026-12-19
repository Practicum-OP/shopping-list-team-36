package ru.practicum.android.shoppinglist.feature.products.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.dao.ItemNameDao
import ru.practicum.android.shoppinglist.core.database.dao.ListDao
import ru.practicum.android.shoppinglist.core.database.dao.ProductDao
import ru.practicum.android.shoppinglist.core.database.entity.ItemNameEntity
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.data.mapper.toDomain
import ru.practicum.android.shoppinglist.feature.products.domain.repository.ProductsRepository

internal class ProductsRepositoryImpl(
    private val database: AppDatabase,
    private val productDao: ProductDao,
    private val listDao: ListDao,
    private val itemNameDao: ItemNameDao,
) : ProductsRepository {

    override fun observeList(listId: Long): Flow<ShoppingList?> =
        listDao.observeById(listId).map { it?.toDomain() }

    override fun observeProducts(listId: Long): Flow<List<Product>> =
        productDao.observeByList(listId).map { products -> products.map { it.toDomain() } }

    override suspend fun addProduct(
        listId: Long,
        name: String,
        quantity: Double,
        unit: MeasureUnit?,
    ): Long? = database.withTransaction {
        if (listDao.getById(listId) == null) {
            return@withTransaction null
        }
        val productId = productDao.insert(
            ProductEntity(
                listId = listId,
                name = name,
                quantity = quantity,
                unit = unit,
                isBought = false,
                position = productDao.nextPosition(listId),
            ),
        )
        itemNameDao.insert(ItemNameEntity(name))
        productId
    }

    override suspend fun updateProduct(
        id: Long,
        name: String,
        quantity: Double,
        unit: MeasureUnit?,
    ): Boolean = database.withTransaction {
        val updatedRows = productDao.update(id, name, quantity, unit)
        if (updatedRows == 0) {
            return@withTransaction false
        }
        itemNameDao.insert(ItemNameEntity(name))
        true
    }

    override suspend fun setBought(productId: Long, isBought: Boolean) {
        productDao.setBought(productId, isBought)
    }

    override suspend fun deleteProduct(productId: Long) {
        productDao.delete(productId)
    }

    override suspend fun deleteAllProducts(listId: Long) {
        productDao.deleteAll(listId)
    }

    override suspend fun deleteBoughtProducts(listId: Long) {
        productDao.deleteBought(listId)
    }

    override suspend fun setSortMode(listId: Long, sortMode: SortMode) {
        listDao.updateSortMode(listId, sortMode)
    }

    /** [productIds] — полный порядок всех товаров списка, включая купленные; см. [ProductsRepository.updateOrder]. */
    override suspend fun updateOrder(listId: Long, productIds: List<Long>) {
        database.withTransaction {
            productIds.forEachIndexed { index, productId ->
                productDao.updatePosition(listId, productId, index)
            }
        }
    }
}
