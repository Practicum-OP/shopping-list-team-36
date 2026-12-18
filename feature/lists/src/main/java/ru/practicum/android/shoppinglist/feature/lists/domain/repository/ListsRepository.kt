package ru.practicum.android.shoppinglist.feature.lists.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList

interface ListsRepository {
    fun observeLists(): Flow<List<ShoppingList>>
    fun searchLists(query: String): Flow<List<ShoppingList>>
    suspend fun getList(listId: Long): ShoppingList?
    suspend fun createList(title: String, icon: ListIcon): Long
    suspend fun renameList(listId: Long, title: String)
    suspend fun changeIcon(listId: Long, icon: ListIcon)
    suspend fun copyList(listId: Long, title: String): Long?
    suspend fun deleteList(listId: Long)
    suspend fun deleteAllLists()
}
