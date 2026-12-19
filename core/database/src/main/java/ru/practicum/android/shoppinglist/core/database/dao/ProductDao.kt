package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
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

    /** Позиция после последнего товара списка, 0 для пустого списка. */
    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM products WHERE list_id = :listId")
    suspend fun nextPosition(listId: Long): Int

    @Insert
    suspend fun insert(product: ProductEntity): Long

    /**
     * Меняет только имя, количество и единицу товара. Список, позиция и отметка
     * «куплено» сохраняются. Возвращает число изменённых строк: 0, если товара нет.
     */
    @Query("UPDATE products SET name = :name, quantity = :quantity, unit = :unit WHERE id = :id")
    suspend fun update(id: Long, name: String, quantity: Double, unit: MeasureUnit?): Int

    @Query("UPDATE products SET position = :position WHERE id = :itemId AND list_id = :listId")
    suspend fun updatePosition(listId: Long, itemId: Long, position: Int)

    @Query("UPDATE products SET is_bought = :isBought WHERE id = :id")
    suspend fun setBought(id: Long, isBought: Boolean)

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
