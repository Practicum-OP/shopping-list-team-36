package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.database.entity.ItemNameEntity

/** Подсказки имён товаров. Имена накапливаются из добавленных и отредактированных товаров. */
@Dao
interface ItemNameDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntity(itemName: ItemNameEntity)

    /** Запоминает имя без пробелов по краям. Пустое имя и повтор не сохраняются. */
    suspend fun insert(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) insertEntity(ItemNameEntity(trimmed))
    }

    /** Имена, содержащие [query] без учёта регистра: сначала начинающиеся с него, затем по алфавиту. */
    @Query(
        "SELECT name FROM item_names WHERE instr(lower(name), lower(:query)) > 0 " +
            "ORDER BY instr(lower(name), lower(:query)), lower(name) LIMIT :limit",
    )
    fun search(query: String, limit: Int): Flow<List<String>>
}
