package ru.practicum.android.shoppinglist.feature.lists.domain.interactor

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.ShoppingList

interface ListsInteractor {
    fun observeLists(): Flow<List<ShoppingList>>
    fun searchLists(query: String): Flow<List<ShoppingList>>
    suspend fun createList(title: String): Long
    suspend fun renameList(listId: Long, title: String)
    suspend fun changeIcon(listId: Long, iconId: Int)
    suspend fun copyList(listId: Long): Long
    suspend fun deleteList(listId: Long)
    suspend fun deleteAllLists()
}
