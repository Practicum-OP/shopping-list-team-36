package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.database.entity.ProductEntity
import ru.practicum.android.shoppinglist.core.model.MeasureUnit

@Dao
interface ProductDao {

    /**
     * Товары списка в порядке его режима сортировки: `ALPHABET` - по названию, `MANUAL` - по position.
     * Поток переотдаёт данные и при смене режима сортировки списка.
     */
    @Query(
        "SELECT products.* FROM products " +
            "JOIN lists ON lists.id = products.list_id " +
            "WHERE products.list_id = :listId " +
            "ORDER BY CASE WHEN lists.sort_mode = 'ALPHABET' THEN lower(products.name) END, " +
            "products.position, products.id",
    )
    fun observeByList(listId: Long): Flow<List<ProductEntity>>

    /** Добавляет некупленный товар в конец списка. Возвращает id товара. */
    @Query(
        "INSERT INTO products (list_id, name, quantity, unit, is_bought, position) " +
            "SELECT :listId, :name, :quantity, :unit, 0, COALESCE(MAX(position) + 1, 0) " +
            "FROM products WHERE list_id = :listId",
    )
    suspend fun insert(listId: Long, name: String, quantity: Double, unit: MeasureUnit?): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Query("UPDATE products SET position = :position WHERE id = :itemId AND list_id = :listId")
    suspend fun updatePosition(listId: Long, itemId: Long, position: Int)

    @Query("UPDATE products SET is_bought = NOT is_bought WHERE id = :id")
    suspend fun toggleBought(id: Long)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM products WHERE list_id = :listId")
    suspend fun deleteAll(listId: Long)

    @Query("DELETE FROM products WHERE list_id = :listId AND is_bought = 1")
    suspend fun deleteBought(listId: Long)

    @Query(
        "INSERT INTO products (list_id, name, quantity, unit, is_bought, position) " +
            "SELECT :targetId, name, quantity, unit, is_bought, position FROM products WHERE list_id = :sourceId",
    )
    suspend fun copyProducts(sourceId: Long, targetId: Long)
}
