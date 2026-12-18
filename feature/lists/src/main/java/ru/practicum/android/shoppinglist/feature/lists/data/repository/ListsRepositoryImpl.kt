package ru.practicum.android.shoppinglist.feature.lists.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.practicum.android.shoppinglist.core.database.AppDatabase
import ru.practicum.android.shoppinglist.core.database.dao.ListDao
import ru.practicum.android.shoppinglist.core.database.dao.ProductDao
import ru.practicum.android.shoppinglist.core.database.entity.ListEntity
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.lists.data.mapper.toDomain
import ru.practicum.android.shoppinglist.feature.lists.domain.repository.ListsRepository

internal class ListsRepositoryImpl(
    private val database: AppDatabase,
    private val dao: ListDao,
    private val productDao: ProductDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) : ListsRepository {

    override fun observeLists(): Flow<List<ShoppingList>> =
        dao.observeAll().map { lists -> lists.map { it.toDomain() } }

    override fun searchLists(query: String): Flow<List<ShoppingList>> =
        dao.search(query).map { lists -> lists.map { it.toDomain() } }

    override suspend fun getList(listId: Long): ShoppingList? = dao.getById(listId)?.toDomain()

    override suspend fun createList(title: String, icon: ListIcon): Long = dao.insert(
        ListEntity(
            title = title,
            icon = icon,
            sortMode = SortMode.MANUAL,
            createdAt = currentTimeMillis(),
        ),
    )

    override suspend fun renameList(listId: Long, title: String) {
        dao.updateTitle(listId, title)
    }

    override suspend fun changeIcon(listId: Long, icon: ListIcon) {
        dao.updateIcon(listId, icon)
    }

    override suspend fun copyList(listId: Long, title: String): Long? = database.withTransaction {
        val source = dao.getById(listId) ?: return@withTransaction null
        val copyId = dao.insert(source.copy(id = 0, title = title, createdAt = currentTimeMillis()))
        productDao.copyProducts(sourceId = listId, targetId = copyId)
        copyId
    }

    override suspend fun deleteList(listId: Long) {
        dao.delete(listId)
    }

    override suspend fun deleteAllLists() {
        dao.deleteAll()
    }
}
