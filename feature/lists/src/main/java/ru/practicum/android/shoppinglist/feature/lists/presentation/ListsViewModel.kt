package ru.practicum.android.shoppinglist.feature.lists.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.feature.lists.domain.interactor.ListsInteractor

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ListsViewModel(
    private val interactor: ListsInteractor,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val searchQuery: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, null)

    private val _dialog = MutableStateFlow<ListsDialog?>(null)
    val dialog: StateFlow<ListsDialog?> = _dialog.asStateFlow()

    private val _events = Channel<ListsEvent>(Channel.BUFFERED)
    val events: Flow<ListsEvent> = _events.receiveAsFlow()

    private val reload = MutableStateFlow(0)

    val uiState: StateFlow<ListsUiState> = reload
        .flatMapLatest { observeLists().onStart { emit(ListsUiState.Loading) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ListsUiState.Loading)

    fun onIntent(intent: ListsIntent) {
        when (intent) {
            is ListsIntent.OpenList -> viewModelScope.launch { _events.send(ListsEvent.OpenList(intent.listId)) }
            ListsIntent.OpenSearch, ListsIntent.ClearSearch -> setSearchQuery("")
            is ListsIntent.ChangeSearchQuery -> if (searchQuery.value != null) setSearchQuery(intent.query)
            ListsIntent.CloseSearch -> setSearchQuery(null)
            ListsIntent.Retry -> reload.update { it + 1 }
            else -> onEditIntent(intent)
        }
    }

    private fun onEditIntent(intent: ListsIntent) {
        when (intent) {
            ListsIntent.CreateList -> _dialog.value = ListsDialog.Create
            is ListsIntent.ConfirmCreate -> confirmCreate(intent.title)
            is ListsIntent.RenameList -> _dialog.value = ListsDialog.Rename(intent.list)
            is ListsIntent.ConfirmRename -> confirmRename(intent.title)
            is ListsIntent.ChangeIcon -> _dialog.value = ListsDialog.IconSheet(intent.list)
            is ListsIntent.SelectIcon -> closeDialog<ListsDialog.IconSheet> {
                interactor.changeIcon(it.list.id, intent.icon)
            }
            is ListsIntent.CopyList -> viewModelScope.launch { interactor.copyList(intent.list.id) }
            is ListsIntent.DeleteList -> _dialog.value = ListsDialog.Delete(intent.list)
            ListsIntent.ConfirmDelete -> closeDialog<ListsDialog.Delete> { interactor.deleteList(it.list.id) }
            ListsIntent.DeleteAllLists -> _dialog.value = ListsDialog.DeleteAll
            ListsIntent.ConfirmDeleteAll -> closeDialog<ListsDialog.DeleteAll> { interactor.deleteAllLists() }
            ListsIntent.DismissDialog -> _dialog.value = null
            else -> Unit
        }
    }

    private fun observeLists(): Flow<ListsUiState> = searchQuery
        .map { it?.trim() }
        .distinctUntilChanged()
        .debounce { query -> if (query.isNullOrEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .flatMapLatest { query ->
            if (query == null) {
                interactor.observeLists().map(::toListsState)
            } else {
                interactor.searchLists(query).map { results -> toSearchState(query, results) }
            }
        }
        .catch { emit(ListsUiState.Error) }

    private fun toListsState(lists: List<ShoppingList>): ListsUiState =
        if (lists.isEmpty()) ListsUiState.Empty else ListsUiState.Content(lists)

    private fun toSearchState(query: String, results: List<ShoppingList>): ListsUiState =
        if (results.isEmpty() && query.isNotEmpty()) {
            ListsUiState.EmptySearch(query)
        } else {
            ListsUiState.Search(query, results)
        }

    private fun setSearchQuery(query: String?) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }

    private fun confirmCreate(title: String) {
        if (_dialog.value != ListsDialog.Create || title.isBlank()) return
        _dialog.value = null
        viewModelScope.launch { interactor.createList(title) }
    }

    private fun confirmRename(title: String) {
        if (title.isBlank()) return
        closeDialog<ListsDialog.Rename> { interactor.renameList(it.list.id, title) }
    }

    private inline fun <reified T : ListsDialog> closeDialog(crossinline action: suspend (T) -> Unit) {
        val dialog = _dialog.value as? T ?: return
        _dialog.value = null
        viewModelScope.launch { action(dialog) }
    }

    private companion object {
        const val KEY_SEARCH_QUERY = "search_query"
        const val SEARCH_DEBOUNCE_MS = 300L
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
