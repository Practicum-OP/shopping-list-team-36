package ru.practicum.android.shoppinglist.feature.lists.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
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
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.feature.lists.domain.interactor.ListsInteractor

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ListsViewModel(
    private val interactor: ListsInteractor,
    private val settingsInteractor: SettingsInteractor,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val searchQuery: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, null)

    private val _dialog = MutableStateFlow(savedStateHandle.get<String>(KEY_DIALOG)?.let(::listsDialogFromJson))
    val dialog: StateFlow<ListsDialog?> = _dialog.asStateFlow()

    private val _events = Channel<ListsEvent>(Channel.BUFFERED)
    val events: Flow<ListsEvent> = _events.receiveAsFlow()

    private val errorHandler = CoroutineExceptionHandler { _, _ -> _events.trySend(ListsEvent.ShowError) }
    private var submitJob: Job? = null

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
            ListsIntent.ToggleTheme -> launchSafely { settingsInteractor.switchThemeMode() }
            ListsIntent.Retry -> reload.update { it + 1 }
            ListsIntent.Logout -> setDialog(ListsDialog.Logout)
            ListsIntent.ConfirmLogout -> closeDialog<ListsDialog.Logout> { _events.send(ListsEvent.Logout) }
            else -> onEditIntent(intent)
        }
    }

    private fun onEditIntent(intent: ListsIntent) {
        when (intent) {
            ListsIntent.CreateList -> setDialog(ListsDialog.Create)
            is ListsIntent.ConfirmCreate -> submit<ListsDialog.Create> { interactor.createList(intent.title) != null }
            is ListsIntent.RenameList -> setDialog(ListsDialog.Rename(intent.list.id, intent.list.title))
            is ListsIntent.ConfirmRename -> submit<ListsDialog.Rename> {
                interactor.renameList(it.listId, intent.title)
            }
            is ListsIntent.ChangeIcon -> setDialog(ListsDialog.IconSheet(intent.list.id, intent.list.icon))
            is ListsIntent.SelectIcon -> closeDialog<ListsDialog.IconSheet> {
                interactor.changeIcon(it.listId, intent.icon)
            }
            is ListsIntent.CopyList -> launchSafely { interactor.copyList(intent.list.id) }
            is ListsIntent.DeleteList -> setDialog(ListsDialog.Delete(intent.list.id, intent.list.title))
            ListsIntent.ConfirmDelete -> closeDialog<ListsDialog.Delete> { interactor.deleteList(it.listId) }
            ListsIntent.DeleteAllLists -> setDialog(ListsDialog.DeleteAll)
            ListsIntent.ConfirmDeleteAll -> closeDialog<ListsDialog.DeleteAll> { interactor.deleteAllLists() }
            ListsIntent.DismissDialog -> setDialog(null)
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

    /** Диалог закрывается, только если интерактор принял ввод; повторное подтверждение до ответа игнорируется. */
    private inline fun <reified T : ListsDialog> submit(crossinline action: suspend (T) -> Boolean) {
        val dialog = _dialog.value as? T ?: return
        if (submitJob?.isActive == true) return
        submitJob = launchSafely {
            if (action(dialog) && _dialog.value == dialog) setDialog(null)
        }
    }

    private inline fun <reified T : ListsDialog> closeDialog(crossinline action: suspend (T) -> Unit) {
        val dialog = _dialog.value as? T ?: return
        setDialog(null)
        launchSafely { action(dialog) }
    }

    private fun launchSafely(block: suspend () -> Unit): Job = viewModelScope.launch(errorHandler) { block() }

    private fun setDialog(dialog: ListsDialog?) {
        _dialog.value = dialog
        savedStateHandle[KEY_DIALOG] = dialog?.toJson()
    }

    private companion object {
        const val KEY_SEARCH_QUERY = "search_query"
        const val KEY_DIALOG = "dialog"
        const val SEARCH_DEBOUNCE_MS = 300L
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
