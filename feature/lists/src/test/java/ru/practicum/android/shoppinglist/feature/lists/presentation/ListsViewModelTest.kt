package ru.practicum.android.shoppinglist.feature.lists.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.lists.domain.interactor.ListsInteractor

@OptIn(ExperimentalCoroutinesApi::class)
class ListsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val interactor = FakeListsInteractor()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsWithLoading() {
        interactor.observeFlow = flow { }

        assertEquals(ListsUiState.Loading, ListsViewModel(interactor, SavedStateHandle()).uiState.value)
    }

    @Test
    fun showsEmptyWhenNoLists() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        assertEquals(ListsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun createdListAppearsAndDeletedLastListShowsEmpty() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.CreateList)
        viewModel.onIntent(ListsIntent.ConfirmCreate("Продукты"))
        val list = (viewModel.uiState.value as ListsUiState.Content).lists.single()
        assertEquals("Продукты", list.title)

        viewModel.onIntent(ListsIntent.DeleteList(list))
        viewModel.onIntent(ListsIntent.ConfirmDelete)
        assertEquals(ListsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun openSearchShowsAllLists() = runTest(dispatcher) {
        interactor.add("Продукты", "Подарки")
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.OpenSearch)

        assertEquals("", viewModel.searchQuery.value)
        assertEquals(ListsUiState.Search("", interactor.lists.value), viewModel.uiState.value)
    }

    @Test
    fun searchIsDebounced() = runTest(dispatcher) {
        interactor.add("Продукты", "Подарки")
        val viewModel = subscribedViewModel()
        viewModel.onIntent(ListsIntent.OpenSearch)

        viewModel.onIntent(ListsIntent.ChangeSearchQuery("П"))
        viewModel.onIntent(ListsIntent.ChangeSearchQuery("Под"))
        advanceTimeBy(DEBOUNCE_MS - 1)
        assertEquals(listOf(""), interactor.searchQueries)
        assertEquals("Под", viewModel.searchQuery.value)

        advanceTimeBy(2)
        assertEquals(listOf("", "Под"), interactor.searchQueries)
        assertEquals(listOf("Подарки"), (viewModel.uiState.value as ListsUiState.Search).results.map { it.title })
    }

    @Test
    fun searchWithoutResultsShowsEmptySearch() = runTest(dispatcher) {
        interactor.add("Продукты")
        val viewModel = subscribedViewModel()
        viewModel.onIntent(ListsIntent.OpenSearch)

        viewModel.onIntent(ListsIntent.ChangeSearchQuery("Пар"))
        advanceTimeBy(DEBOUNCE_MS + 1)

        assertEquals(ListsUiState.EmptySearch("Пар"), viewModel.uiState.value)
    }

    @Test
    fun clearSearchResetsQueryAndCloseSearchReturnsLists() = runTest(dispatcher) {
        interactor.add("Продукты")
        val viewModel = subscribedViewModel()
        viewModel.onIntent(ListsIntent.OpenSearch)
        viewModel.onIntent(ListsIntent.ChangeSearchQuery("Пар"))
        advanceTimeBy(DEBOUNCE_MS + 1)

        viewModel.onIntent(ListsIntent.ClearSearch)
        assertEquals(ListsUiState.Search("", interactor.lists.value), viewModel.uiState.value)

        viewModel.onIntent(ListsIntent.CloseSearch)
        assertNull(viewModel.searchQuery.value)
        assertEquals(ListsUiState.Content(interactor.lists.value), viewModel.uiState.value)
    }

    @Test
    fun queryChangeOutsideSearchIsIgnored() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.ChangeSearchQuery("Пар"))

        assertNull(viewModel.searchQuery.value)
    }

    @Test
    fun searchQueryIsRestoredFromSavedState() = runTest(dispatcher) {
        interactor.add("Продукты", "Подарки")

        val viewModel = subscribedViewModel(SavedStateHandle(mapOf("search_query" to "Прод")))
        advanceTimeBy(DEBOUNCE_MS + 1)

        assertEquals("Прод", viewModel.searchQuery.value)
        assertEquals(listOf("Продукты"), (viewModel.uiState.value as ListsUiState.Search).results.map { it.title })
    }

    @Test
    fun errorAndRetry() = runTest(dispatcher) {
        interactor.observeFlow = flow { throw IllegalStateException("db") }
        val viewModel = subscribedViewModel()
        assertEquals(ListsUiState.Error, viewModel.uiState.value)

        interactor.observeFlow = null
        interactor.add("Продукты")
        viewModel.onIntent(ListsIntent.Retry)

        assertEquals(ListsUiState.Content(interactor.lists.value), viewModel.uiState.value)
    }

    @Test
    fun createWithBlankTitleKeepsDialog() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.CreateList)
        viewModel.onIntent(ListsIntent.ConfirmCreate("  "))

        assertEquals(ListsDialog.Create, viewModel.dialog.value)
        assertTrue(interactor.lists.value.isEmpty())
    }

    @Test
    fun renameClosesDialogAndUpdatesList() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.RenameList(list))
        assertEquals(ListsDialog.Rename(list), viewModel.dialog.value)
        viewModel.onIntent(ListsIntent.ConfirmRename("Дача"))

        assertNull(viewModel.dialog.value)
        assertEquals("Дача", interactor.lists.value.single().title)
    }

    @Test
    fun selectIconAppliesToListFromSheet() = runTest(dispatcher) {
        val list = interactor.add("Питомцы").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.ChangeIcon(list))
        assertEquals(ListsDialog.IconSheet(list), viewModel.dialog.value)
        viewModel.onIntent(ListsIntent.SelectIcon(ListIcon.PETS))

        assertNull(viewModel.dialog.value)
        assertEquals(ListIcon.PETS, interactor.lists.value.single().icon)
    }

    @Test
    fun dismissDialogChangesNothing() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.DeleteList(list))
        viewModel.onIntent(ListsIntent.DismissDialog)
        viewModel.onIntent(ListsIntent.ConfirmDelete)

        assertNull(viewModel.dialog.value)
        assertEquals(listOf(list), interactor.lists.value)
    }

    @Test
    fun deleteAllAfterConfirm() = runTest(dispatcher) {
        interactor.add("Продукты", "Подарки")
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.DeleteAllLists)
        assertEquals(ListsDialog.DeleteAll, viewModel.dialog.value)
        viewModel.onIntent(ListsIntent.ConfirmDeleteAll)

        assertNull(viewModel.dialog.value)
        assertEquals(ListsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun copyAddsList() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.CopyList(list))

        assertEquals(listOf(list.id), interactor.copiedIds)
    }

    @Test
    fun openListSendsEvent() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.events.test {
            viewModel.onIntent(ListsIntent.OpenList(7))
            assertEquals(ListsEvent.OpenList(7), awaitItem())
        }
    }

    private fun TestScope.subscribedViewModel(handle: SavedStateHandle = SavedStateHandle()): ListsViewModel {
        val viewModel = ListsViewModel(interactor, handle)
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    private class FakeListsInteractor : ListsInteractor {
        val lists = MutableStateFlow(emptyList<ShoppingList>())
        val searchQueries = mutableListOf<String>()
        val copiedIds = mutableListOf<Long>()
        var observeFlow: Flow<List<ShoppingList>>? = null
        private var nextId = 1L

        fun add(vararg titles: String): List<ShoppingList> = titles.map { title ->
            ShoppingList(id = nextId++, title = title, icon = ListIcon.DEFAULT, sortMode = SortMode.MANUAL)
                .also { lists.value += it }
        }

        override fun observeLists(): Flow<List<ShoppingList>> = observeFlow ?: lists

        override fun searchLists(query: String): Flow<List<ShoppingList>> {
            searchQueries += query
            return lists.map { all -> all.filter { it.title.contains(query, ignoreCase = true) } }
        }

        override suspend fun createList(title: String): Long = add(title.trim()).single().id

        override suspend fun renameList(listId: Long, title: String) = update(listId) { it.copy(title = title) }

        override suspend fun changeIcon(listId: Long, icon: ListIcon) = update(listId) { it.copy(icon = icon) }

        override suspend fun copyList(listId: Long): Long {
            copiedIds += listId
            return add(lists.value.first { it.id == listId }.title + " (Копия)").single().id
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

    private companion object {
        const val DEBOUNCE_MS = 300L
    }
}
