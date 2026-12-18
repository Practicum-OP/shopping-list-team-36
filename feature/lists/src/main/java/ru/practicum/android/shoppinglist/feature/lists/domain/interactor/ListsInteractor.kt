package ru.practicum.android.shoppinglist.feature.lists.domain.interactor

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList

interface ListsInteractor {
    fun observeLists(): Flow<List<ShoppingList>>
    fun searchLists(query: String): Flow<List<ShoppingList>>

    /** Создаёт список с названием без пробелов по краям. Возвращает id или null, если название пустое. */
    suspend fun createList(title: String): Long?

    /** Переименовывает список. Возвращает false, если новое название пустое: список не меняется. */
    suspend fun renameList(listId: Long, title: String): Boolean

    suspend fun changeIcon(listId: Long, icon: ListIcon)
    suspend fun copyList(listId: Long): Long
    suspend fun deleteList(listId: Long)
    suspend fun deleteAllLists()
}
