package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor

/** Состояние экрана товаров, наблюдение за данными и действия со списком. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ProductsStateStore(
    private val listId: Long,
    private val interactor: ProductsInteractor,
    private val scope: CoroutineScope,
    private val savedStateHandle: SavedStateHandle,
    private val quantityFormatter: ProductsQuantityFormatter,
    private val errorHandler: CoroutineExceptionHandler,
) {

    private val _uiState = MutableStateFlow(restoreProductsUiState(savedStateHandle))
    val uiState: StateFlow<ProductsUiState> = _uiState.asStateFlow()
    val state: ProductsUiState
        get() = _uiState.value

    private val reload = MutableStateFlow(0)

    var list: ShoppingList? = null
        private set
    private var isListLoaded = false

    /** Список был загружен, а потом его удалили: на планшете это возможно, пока открыта правая панель. */
    private var isListDeleted = false
    var isLoadFailed = false
        private set

    /** Последний снимок товаров из Room; оптимистичные операции накладываются на него в [render]. */
    var products: List<Product>? = null
        private set
    private var pendingSortMode: SortMode? = null
    private var pendingSortOperationId: Long? = null
    private var nextSortOperationId = 0L
    private val pending = ProductsPendingOperations()

    var formVersion = 0L

    init {
        scope.launch {
            reload
                .flatMapLatest {
                    combine(
                        // Название ставим сразу: если товары не загрузятся, шапка всё равно его покажет
                        interactor.observeList(listId).retryProductsLoad().onEach { list ->
                            if (list != null && list.title != state.listTitle) {
                                update { it.copy(listTitle = list.title) }
                            }
                        },
                        interactor.observeProducts(listId).retryProductsLoad(),
                    ) { list, products -> LoadedData(list, products) }
                        .catch { handleLoadError(it) }
                }
                .collect { data -> handleLoaded(data.list, data.products) }
        }
    }

    fun update(transform: (ProductsUiState) -> ProductsUiState) {
        _uiState.update(transform)
        persistProductsUiState(savedStateHandle, _uiState.value)
    }

    /** Заново подписывается на данные после ошибки загрузки. */
    fun retry() {
        if (state.listState !is ProductsListState.Error) return

        isLoadFailed = false
        isListLoaded = false
        isListDeleted = false
        list = null
        products = null
        pendingSortMode = null
        pendingSortOperationId = null
        pending.clear()
        formVersion++
        update {
            it.copy(
                listState = ProductsListState.Loading,
                form = ProductFormState.Closed,
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            )
        }
        reload.update { it + 1 }
    }

    fun render() {
        if (isLoadFailed || !isListLoaded) return

        val currentList = list
        val listTitle = currentList?.title.orEmpty()
        val loadedProducts = products
        val nextListState = if (currentList == null) {
            // Удаление - не ошибка загрузки: панель сейчас закроется, заглушка только мелькнула бы
            if (isListDeleted) ProductsListState.Loading else ProductsListState.Error
        } else if (loadedProducts == null) {
            null
        } else {
            val sortMode = pendingSortMode ?: currentList.sortMode
            val ordered = pending.apply(loadedProducts).sortedFor(sortMode)
            if (ordered.isEmpty()) {
                ProductsListState.Empty(sortMode = sortMode)
            } else {
                ProductsListState.Content(
                    items = ordered.map { it.toProductCardUi(quantityFormatter) },
                    sortMode = sortMode,
                )
            }
        }

        if (nextListState != null) {
            update {
                it.copy(
                    listTitle = listTitle,
                    listState = nextListState,
                    isMenuOpen = it.isMenuOpen &&
                        (nextListState is ProductsListState.Content || nextListState is ProductsListState.Empty),
                )
            }
        }
    }

    fun launchSafely(
        onError: () -> Unit = {},
        block: suspend () -> Unit,
    ): Job = scope.launch(errorHandler) {
        runCatching { block() }
            .onFailure { error ->
                if (error is CancellationException) throw error
                onError()
                throw error
            }
    }

    fun handleListIntent(intent: ProductsIntent.ListAction) {
        when (intent) {
            is ProductsIntent.ListAction.ToggleBought -> toggleBought(intent.productId)
            is ProductsIntent.ListAction.SortModeChange -> changeSortMode(intent.sortMode)
            is ProductsIntent.ListAction.Move -> move(intent.from, intent.to)
        }
    }

    private fun toggleBought(productId: Long) {
        val content = state.listState as? ProductsListState.Content
        val product = content?.items?.firstOrNull { it.id == productId }
        if (product != null) {
            val newValue = !product.isBought
            val operationId = pending.toggleBought(productId, newValue)
            render()
            launchSafely(
                onError = {
                    if (pending.clearBought(productId, operationId)) render()
                },
            ) {
                interactor.setBought(productId, newValue)
            }
        }
    }

    private fun changeSortMode(sortMode: SortMode) {
        update { it.copy(isMenuOpen = false) }
        val currentSortMode = when (val listState = state.listState) {
            is ProductsListState.Content -> listState.sortMode
            is ProductsListState.Empty -> listState.sortMode
            else -> return
        }
        if (currentSortMode == sortMode) return

        val operationId = ++nextSortOperationId
        pendingSortMode = sortMode
        pendingSortOperationId = operationId
        render()

        launchSafely(
            onError = {
                if (pendingSortOperationId == operationId) {
                    pendingSortMode = null
                    pendingSortOperationId = null
                    render()
                }
            },
        ) {
            interactor.setSortMode(listId, sortMode)
        }
    }

    /** Перемещение приходит один раз на drop; UI держит локальный порядок во время перетаскивания. */
    private fun move(from: Int, to: Int) {
        val content = state.listState as? ProductsListState.Content ?: return
        val isManualSort = content.sortMode == SortMode.MANUAL
        val areIndicesValid = from in content.items.indices &&
            to in content.items.indices &&
            from != to
        if (!isManualSort || !areIndicesValid) return

        val productIds = content.items.toMutableList()
            .apply { add(to, removeAt(from)) }
            .map { it.id }
        val operationId = pending.move(productIds)
        render()

        launchSafely(
            onError = {
                if (pending.clearMove(operationId)) render()
            },
        ) {
            interactor.updateOrder(listId, productIds)
        }
    }

    private fun handleLoaded(valueList: ShoppingList?, valueProducts: List<Product>) {
        isListDeleted = valueList == null && (isListDeleted || list != null)
        list = valueList
        isListLoaded = true
        products = valueProducts
        pending.reconcile(valueProducts)

        if (valueList == null) {
            pendingSortMode = null
            pendingSortOperationId = null
            pending.clear()
            formVersion++
            update {
                it.copy(
                    form = ProductFormState.Closed,
                    isMenuOpen = false,
                    dialog = DeleteDialogState.None,
                )
            }
        } else if (pendingSortMode == valueList.sortMode) {
            pendingSortMode = null
            pendingSortOperationId = null
        }
        render()
    }

    private fun handleLoadError(error: Throwable) {
        isLoadFailed = true
        isListLoaded = false
        list = null
        products = null
        pendingSortMode = null
        pendingSortOperationId = null
        pending.clear()
        formVersion++
        update {
            it.copy(
                listState = ProductsListState.Error,
                form = ProductFormState.Closed,
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            )
        }
        errorHandler.handleException(EmptyCoroutineContext, error)
    }

    private data class LoadedData(
        val list: ShoppingList?,
        val products: List<Product>,
    )
}
