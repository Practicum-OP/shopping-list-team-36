package ru.practicum.android.shoppinglist.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon

@Dao
interface ListDao {

    @Query("SELECT * FROM lists ORDER BY created_at DESC, id DESC")
    fun observeAll(): Flow<List<ListEntity>>

    @Query("SELECT * FROM lists WHERE instr(lower(title), lower(:query)) > 0 ORDER BY created_at DESC, id DESC")
    fun search(query: String): Flow<List<ListEntity>>

    @Insert
    suspend fun insert(list: ListEntity): Long

    @Query("UPDATE lists SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    @Query("UPDATE lists SET icon = :icon WHERE id = :id")
    suspend fun updateIcon(id: Long, icon: ListIcon)

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM lists")
    suspend fun deleteAll()
}
