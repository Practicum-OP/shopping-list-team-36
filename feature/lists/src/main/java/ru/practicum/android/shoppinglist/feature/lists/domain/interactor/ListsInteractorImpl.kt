package ru.practicum.android.shoppinglist.feature.lists.domain.interactor

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.feature.lists.domain.repository.ListsRepository

internal class ListsInteractorImpl(
    private val repository: ListsRepository,
) : ListsInteractor {

    override fun observeLists(): Flow<List<ShoppingList>> = repository.observeLists()

    override fun searchLists(query: String): Flow<List<ShoppingList>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) repository.observeLists() else repository.searchLists(trimmed)
    }

    override suspend fun createList(title: String): Long? {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return null
        return repository.createList(trimmed, ListIcon.DEFAULT)
    }

    override suspend fun renameList(listId: Long, title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return false
        repository.renameList(listId, trimmed)
        return true
    }

    override suspend fun changeIcon(listId: Long, icon: ListIcon) {
        repository.changeIcon(listId, icon)
    }

    override suspend fun copyList(listId: Long): Long {
        val source = checkNotNull(repository.getList(listId)) { "List $listId not found" }
        return checkNotNull(repository.copyList(listId, "${source.title}$COPY_SUFFIX")) { "List $listId not found" }
    }

    override suspend fun deleteList(listId: Long) {
        repository.deleteList(listId)
    }

    override suspend fun deleteAllLists() {
        repository.deleteAllLists()
    }

    private companion object {
        const val COPY_SUFFIX = " (Копия)"
    }
}
