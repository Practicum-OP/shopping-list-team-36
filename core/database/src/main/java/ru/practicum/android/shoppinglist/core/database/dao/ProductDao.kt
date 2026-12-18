package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Dao
import androidx.room.Query

@Dao
interface ProductDao {

    @Query(
        "INSERT INTO products (list_id, name, quantity, unit, is_bought, position) " +
            "SELECT :targetId, name, quantity, unit, is_bought, position FROM products WHERE list_id = :sourceId",
    )
    suspend fun copyProducts(sourceId: Long, targetId: Long)
}
