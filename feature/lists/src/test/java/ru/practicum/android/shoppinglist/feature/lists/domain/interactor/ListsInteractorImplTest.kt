package ru.practicum.android.shoppinglist.feature.lists.domain.interactor

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.lists.domain.repository.ListsRepository

class ListsInteractorImplTest {

    private val repository = FakeListsRepository()
    private val interactor = ListsInteractorImpl(repository)

    @Test
    fun createListTrimsTitleAndUsesDefaultIcon() = runTest {
        val id = requireNotNull(interactor.createList("  Продукты  "))

        val list = repository.lists.value.single()
        assertEquals(id, list.id)
        assertEquals("Продукты", list.title)
        assertEquals(ListIcon.DEFAULT, list.icon)
    }

    @Test
    fun createListWithBlankTitleReturnsNull() = runTest {
        assertNull(interactor.createList("   "))
        assertTrue(repository.lists.value.isEmpty())
    }

    @Test
    fun renameListTrimsTitle() = runTest {
        val id = requireNotNull(interactor.createList("Продукты"))

        assertTrue(interactor.renameList(id, "  Дача "))

        assertEquals("Дача", repository.lists.value.single().title)
    }

    @Test
    fun renameListIgnoresBlankTitle() = runTest {
        val id = requireNotNull(interactor.createList("Продукты"))

        assertFalse(interactor.renameList(id, "  "))

        assertEquals("Продукты", repository.lists.value.single().title)
    }

    @Test
    fun changeIconUpdatesList() = runTest {
        val id = requireNotNull(interactor.createList("Питомцы"))

        interactor.changeIcon(id, ListIcon.PETS)

        assertEquals(ListIcon.PETS, repository.lists.value.single().icon)
    }

    @Test
    fun copyListAddsCopySuffix() = runTest {
        val id = requireNotNull(interactor.createList("Продукты"))

        val copyId = interactor.copyList(id)

        val copy = repository.lists.value.single { it.id == copyId }
        assertEquals("Продукты (Копия)", copy.title)
    }

    @Test
    fun copyOfMissingListFails() = runTest {
        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { interactor.copyList(42) }
        }
    }

    @Test
    fun searchWithBlankQueryReturnsAllLists() = runTest {
        interactor.createList("Продукты")
        interactor.createList("Подарки")

        interactor.searchLists("   ").test {
            assertEquals(2, awaitItem().size)
        }
        assertEquals(emptyList<String>(), repository.searchQueries)
    }

    @Test
    fun searchPassesTrimmedQuery() = runTest {
        interactor.createList("Продукты")
        interactor.createList("Подарки")

        interactor.searchLists(" Подар ").test {
            assertEquals(listOf("Подарки"), awaitItem().map { it.title })
        }
        assertEquals(listOf("Подар"), repository.searchQueries)
    }

    @Test
    fun observeListsEmitsChanges() = runTest {
        interactor.observeLists().test {
            assertEquals(emptyList<ShoppingList>(), awaitItem())
            val id = requireNotNull(interactor.createList("Продукты"))
            assertEquals(listOf("Продукты"), awaitItem().map { it.title })
            interactor.deleteList(id)
            assertEquals(emptyList<ShoppingList>(), awaitItem())
        }
    }

    @Test
    fun deleteAllListsClearsEverything() = runTest {
        interactor.createList("Продукты")
        interactor.createList("Подарки")

        interactor.deleteAllLists()

        assertTrue(repository.lists.value.isEmpty())
    }

    private class FakeListsRepository : ListsRepository {
        val lists = MutableStateFlow(emptyList<ShoppingList>())
        val searchQueries = mutableListOf<String>()
        private var nextId = 1L

        override fun observeLists(): Flow<List<ShoppingList>> = lists

        override fun searchLists(query: String): Flow<List<ShoppingList>> {
            searchQueries += query
            return lists.map { all -> all.filter { it.title.contains(query, ignoreCase = true) } }
        }

        override suspend fun getList(listId: Long): ShoppingList? = lists.value.find { it.id == listId }

        override suspend fun createList(title: String, icon: ListIcon): Long {
            val id = nextId++
            lists.value += ShoppingList(id = id, title = title, icon = icon, sortMode = SortMode.MANUAL)
            return id
        }

        override suspend fun renameList(listId: Long, title: String) = update(listId) { it.copy(title = title) }

        override suspend fun changeIcon(listId: Long, icon: ListIcon) = update(listId) { it.copy(icon = icon) }

        override suspend fun copyList(listId: Long, title: String): Long? {
            val source = getList(listId) ?: return null
            val id = nextId++
            lists.value += source.copy(id = id, title = title)
            return id
        }

        override suspend fun deleteList(listId: Long) {
            lists.value = lists.value.filterNot { it.id == listId }
        }

        override suspend fun deleteAllLists() {
            lists.value = emptyList()
        }

        private fun update(listId: Long, transform: (ShoppingList) -> ShoppingList) {
            lists.value = lists.value.map { if (it.id == listId) transform(it) else it }
        }
    }
}
