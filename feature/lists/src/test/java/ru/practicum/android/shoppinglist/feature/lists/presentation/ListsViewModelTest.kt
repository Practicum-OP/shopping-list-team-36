package ru.practicum.android.shoppinglist.feature.lists.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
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
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.core.model.ThemeMode
import ru.practicum.android.shoppinglist.feature.lists.domain.interactor.ListsInteractor

@OptIn(ExperimentalCoroutinesApi::class)
class ListsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val interactor = FakeListsInteractor()
    private val settings = FakeSettingsInteractor()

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

        assertEquals(ListsUiState.Loading, ListsViewModel(interactor, settings, SavedStateHandle()).uiState.value)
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
    fun searchErrorAndRetryKeepQuery() = runTest(dispatcher) {
        interactor.add("Продукты", "Дом")
        val viewModel = subscribedViewModel()
        interactor.searchFailure = IllegalStateException("db")
        viewModel.onIntent(ListsIntent.OpenSearch)
        viewModel.onIntent(ListsIntent.ChangeSearchQuery("дом"))
        advanceTimeBy(DEBOUNCE_MS + 1)
        assertEquals(ListsUiState.Error, viewModel.uiState.value)

        interactor.searchFailure = null
        viewModel.onIntent(ListsIntent.Retry)
        assertEquals(ListsUiState.Loading, viewModel.uiState.value)
        advanceTimeBy(DEBOUNCE_MS + 1)

        assertEquals(ListsUiState.Search("дом", listOf(interactor.lists.value[1])), viewModel.uiState.value)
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
    fun repeatedConfirmCreatesOneList() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()
        val gate = CompletableDeferred<Unit>()
        interactor.createGate = gate

        viewModel.onIntent(ListsIntent.CreateList)
        viewModel.onIntent(ListsIntent.ConfirmCreate("Продукты"))
        viewModel.onIntent(ListsIntent.ConfirmCreate("Продукты"))
        assertEquals(ListsDialog.Create, viewModel.dialog.value)
        gate.complete(Unit)

        assertNull(viewModel.dialog.value)
        assertEquals(1, interactor.lists.value.size)
    }

    @Test
    fun renameWithBlankTitleKeepsDialog() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.RenameList(list))
        viewModel.onIntent(ListsIntent.ConfirmRename("  "))

        assertEquals(ListsDialog.Rename(list.id, "Продукты"), viewModel.dialog.value)
        assertEquals("Продукты", interactor.lists.value.single().title)
    }

    @Test
    fun renameClosesDialogAndUpdatesList() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.RenameList(list))
        assertEquals(ListsDialog.Rename(list.id, "Продукты"), viewModel.dialog.value)
        viewModel.onIntent(ListsIntent.ConfirmRename("Дача"))

        assertNull(viewModel.dialog.value)
        assertEquals("Дача", interactor.lists.value.single().title)
    }

    @Test
    fun selectIconAppliesToListFromSheet() = runTest(dispatcher) {
        val list = interactor.add("Питомцы").single()
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.ChangeIcon(list))
        assertEquals(ListsDialog.IconSheet(list.id, ListIcon.DEFAULT), viewModel.dialog.value)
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
    fun databaseErrorSendsShowErrorEvent() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        interactor.failure = IllegalStateException("db")
        val viewModel = subscribedViewModel()

        viewModel.events.test {
            viewModel.onIntent(ListsIntent.DeleteList(list))
            viewModel.onIntent(ListsIntent.ConfirmDelete)
            assertEquals(ListsEvent.ShowError, awaitItem())

            viewModel.onIntent(ListsIntent.CopyList(list))
            assertEquals(ListsEvent.ShowError, awaitItem())
        }
        assertEquals(listOf(list), interactor.lists.value)
    }

    @Test
    fun failedCreateKeepsDialogAndSendsShowError() = runTest(dispatcher) {
        interactor.failure = IllegalStateException("db")
        val viewModel = subscribedViewModel()

        viewModel.events.test {
            viewModel.onIntent(ListsIntent.CreateList)
            viewModel.onIntent(ListsIntent.ConfirmCreate("Продукты"))
            assertEquals(ListsEvent.ShowError, awaitItem())
        }
        assertEquals(ListsDialog.Create, viewModel.dialog.value)
    }

    @Test
    fun openDialogIsRestoredAfterProcessDeath() = runTest(dispatcher) {
        val list = interactor.add("Продукты").single()
        val handle = SavedStateHandle()
        subscribedViewModel(handle).onIntent(ListsIntent.RenameList(list))

        val restored = subscribedViewModel(handle.copy())

        assertEquals(ListsDialog.Rename(list.id, "Продукты"), restored.dialog.value)
        restored.onIntent(ListsIntent.ConfirmRename("Дача"))
        assertEquals("Дача", interactor.lists.value.single().title)
    }

    @Test
    fun closedDialogIsNotRestored() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val viewModel = subscribedViewModel(handle)
        viewModel.onIntent(ListsIntent.DeleteAllLists)
        viewModel.onIntent(ListsIntent.DismissDialog)

        assertNull(subscribedViewModel(handle.copy()).dialog.value)
    }

    @Test
    fun openListSendsEvent() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.events.test {
            viewModel.onIntent(ListsIntent.OpenList(7))
            assertEquals(ListsEvent.OpenList(7), awaitItem())
        }
    }

    @Test
    fun confirmedLogoutClosesDialogAndSendsEvent() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.events.test {
            viewModel.onIntent(ListsIntent.Logout)
            assertEquals(ListsDialog.Logout, viewModel.dialog.value)
            expectNoEvents()

            viewModel.onIntent(ListsIntent.ConfirmLogout)
            assertNull(viewModel.dialog.value)
            assertEquals(ListsEvent.Logout, awaitItem())

            // Второе нажатие, пока диалог закрывается
            viewModel.onIntent(ListsIntent.ConfirmLogout)
            expectNoEvents()
        }
    }

    @Test
    fun cancelledLogoutChangesNothing() = runTest(dispatcher) {
        val lists = interactor.add("Продукты")
        val viewModel = subscribedViewModel()

        viewModel.events.test {
            viewModel.onIntent(ListsIntent.Logout)
            viewModel.onIntent(ListsIntent.DismissDialog)

            assertNull(viewModel.dialog.value)
            assertEquals(ListsUiState.Content(lists), viewModel.uiState.value)
            expectNoEvents()
        }
    }

    @Test
    fun toggleThemeSwitchesThemeMode() = runTest(dispatcher) {
        val viewModel = subscribedViewModel()

        viewModel.onIntent(ListsIntent.ToggleTheme)
        assertEquals(ThemeMode.DARK, settings.themeMode.value)

        viewModel.onIntent(ListsIntent.ToggleTheme)
        assertEquals(ThemeMode.LIGHT, settings.themeMode.value)
    }

    private fun TestScope.subscribedViewModel(handle: SavedStateHandle = SavedStateHandle()): ListsViewModel {
        val viewModel = ListsViewModel(interactor, settings, handle)
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    /** Новый SavedStateHandle с теми же значениями: так ViewModel видит состояние после смерти процесса. */
    private fun SavedStateHandle.copy(): SavedStateHandle = SavedStateHandle(keys().associateWith { get<Any?>(it) })

    private class FakeListsInteractor : ListsInteractor {
        val lists = MutableStateFlow(emptyList<ShoppingList>())
        val searchQueries = mutableListOf<String>()
        val copiedIds = mutableListOf<Long>()
        var observeFlow: Flow<List<ShoppingList>>? = null
        var failure: Exception? = null
        var searchFailure: Exception? = null
        var createGate: CompletableDeferred<Unit>? = null
        private var nextId = 1L

        fun add(vararg titles: String): List<ShoppingList> = titles.map { title ->
            ShoppingList(id = nextId++, title = title, icon = ListIcon.DEFAULT, sortMode = SortMode.MANUAL)
                .also { lists.value += it }
        }

        override fun observeLists(): Flow<List<ShoppingList>> = observeFlow ?: lists

        override fun searchLists(query: String): Flow<List<ShoppingList>> {
            searchQueries += query
            searchFailure?.let { error -> return flow { throw error } }
            return lists.map { all -> all.filter { it.title.contains(query, ignoreCase = true) } }
        }

        override suspend fun createList(title: String): Long? {
            failure?.let { throw it }
            createGate?.await()
            return if (title.isBlank()) null else add(title.trim()).single().id
        }

        override suspend fun renameList(listId: Long, title: String): Boolean {
            if (title.isBlank()) return false
            update(listId) { it.copy(title = title.trim()) }
            return true
        }

        override suspend fun changeIcon(listId: Long, icon: ListIcon) = update(listId) { it.copy(icon = icon) }

        override suspend fun copyList(listId: Long): Long {
            failure?.let { throw it }
            copiedIds += listId
            return add(lists.value.first { it.id == listId }.title + " (Копия)").single().id
        }

        override suspend fun deleteList(listId: Long) {
            failure?.let { throw it }
            lists.value = lists.value.filterNot { it.id == listId }
        }

        override suspend fun deleteAllLists() {
            lists.value = emptyList()
        }

        private fun update(listId: Long, transform: (ShoppingList) -> ShoppingList) {
            lists.value = lists.value.map { if (it.id == listId) transform(it) else it }
        }
    }

    private class FakeSettingsInteractor : SettingsInteractor {
        val themeMode = MutableStateFlow(ThemeMode.LIGHT)

        override fun observeThemeMode(): Flow<ThemeMode> = themeMode

        override suspend fun switchThemeMode() {
            themeMode.value = if (themeMode.value == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
        }

        override fun observeOnboardingShown(): Flow<Boolean> = MutableStateFlow(true)

        override suspend fun setOnboardingShown() = Unit
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
    }
}
