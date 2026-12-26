package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor
import ru.practicum.android.shoppinglist.feature.products.navigation.ProductsRoute

/**
 * ViewModel экрана товаров.
 *
 * На планшете `listId` приходит явно через [explicitListId], потому что экран товаров
 * открыт правой панелью без своего маршрута. Иначе `listId` читается из `SavedStateHandle`
 * по ключу `"listId"` — он совпадает с именем аргумента маршрута [ProductsRoute]. Если ключа нет,
 * используется типобезопасное чтение через `savedStateHandle.toRoute<ProductsRoute>()`.
 */
class ProductsViewModel(
    private val interactor: ProductsInteractor,
    private val savedStateHandle: SavedStateHandle,
    private val quantityFormatter: ProductsQuantityFormatter,
    explicitListId: Long? = null,
) : ViewModel() {

    private val listId: Long = explicitListId
        ?: savedStateHandle.get<Long>("listId")
        ?: savedStateHandle.toRoute<ProductsRoute>().listId

    private val _events = Channel<ProductsEvent>(Channel.BUFFERED)
    val events: Flow<ProductsEvent> = _events.receiveAsFlow()

    private val errorHandler = CoroutineExceptionHandler { _, _ ->
        _events.trySend(ProductsEvent.ShowError)
    }

    private val store = ProductsStateStore(
        listId = listId,
        interactor = interactor,
        scope = viewModelScope,
        savedStateHandle = savedStateHandle,
        quantityFormatter = quantityFormatter,
        errorHandler = errorHandler,
    )
    val uiState: StateFlow<ProductsUiState> = store.uiState

    private val formController = ProductsFormController(listId, interactor, store)

    fun onIntent(intent: ProductsIntent) {
        when (intent) {
            is ProductsIntent.Form -> formController.handle(intent)
            is ProductsIntent.ListAction -> store.handleListIntent(intent)
            is ProductsIntent.Overlay -> handleOverlayIntent(intent)
            ProductsIntent.Retry -> store.retry()
        }
    }

    private fun handleOverlayIntent(intent: ProductsIntent.Overlay) {
        when (intent) {
            ProductsIntent.Overlay.MenuClick -> toggleMenu()
            ProductsIntent.Overlay.DismissMenu -> store.update { it.copy(isMenuOpen = false) }
            ProductsIntent.Overlay.DeleteAll -> openDeleteDialog(DeleteDialogState.DeleteAll)
            ProductsIntent.Overlay.DeleteBought -> openDeleteDialog(DeleteDialogState.DeleteBought)
            is ProductsIntent.Overlay.DeleteItem ->
                openDeleteDialog(DeleteDialogState.DeleteItem(intent.productId, intent.productName))
            ProductsIntent.Overlay.ConfirmDelete -> confirmDelete()
            ProductsIntent.Overlay.DismissDialog -> setDialog(DeleteDialogState.None)
        }
    }

    private fun toggleMenu() {
        val state = store.state
        val canShowMenu = state.listState is ProductsListState.Content ||
            state.listState is ProductsListState.Empty
        if (!canShowMenu || state.form != ProductFormState.Closed) return

        store.update {
            it.copy(
                isMenuOpen = !it.isMenuOpen,
                dialog = DeleteDialogState.None,
            )
        }
    }

    private fun openDeleteDialog(target: DeleteDialogState) {
        val content = store.state.listState as? ProductsListState.Content ?: return
        if (target == DeleteDialogState.DeleteBought && content.items.none { it.isBought }) return

        store.formVersion++
        store.update {
            it.copy(
                isMenuOpen = false,
                form = ProductFormState.Closed,
                dialog = target,
            )
        }
    }

    private fun confirmDelete() {
        when (store.state.dialog) {
            DeleteDialogState.DeleteAll -> closeDialog<DeleteDialogState.DeleteAll> {
                interactor.deleteAllProducts(listId)
            }

            DeleteDialogState.DeleteBought -> closeDialog<DeleteDialogState.DeleteBought> {
                interactor.deleteBoughtProducts(listId)
            }

            is DeleteDialogState.DeleteItem -> closeDialog<DeleteDialogState.DeleteItem> {
                interactor.deleteProduct(it.productId)
            }

            DeleteDialogState.None -> Unit
        }
    }

    private fun setDialog(dialog: DeleteDialogState) {
        store.update { it.copy(dialog = dialog) }
    }

    private inline fun <reified T : DeleteDialogState> closeDialog(
        crossinline action: suspend (T) -> Unit,
    ) {
        val dialog = store.state.dialog as? T ?: return
        setDialog(DeleteDialogState.None)
        store.launchSafely { action(dialog) }
    }
}
