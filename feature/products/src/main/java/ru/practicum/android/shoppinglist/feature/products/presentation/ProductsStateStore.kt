package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
    private val onFailure: (Throwable) -> Unit,
) {

    private val _screenState = MutableStateFlow(restoreProductsScreenState(savedStateHandle))
    val screenState: StateFlow<ProductsScreenState> = _screenState.asStateFlow()
    val state: ProductsScreenState
        get() = _screenState.value

    private val reload = MutableStateFlow(0)

    private var list: ShoppingList? = null
    private var isListLoaded = false
    private var isLoadFailed = false

    /** Последний снимок товаров из Room; оптимистичные операции накладываются на него в [render]. */
    private var products: List<Product>? = null
    private var pendingSortMode: SortMode? = null
    private val pending = ProductsPendingOperations()

    var formVersion = 0L

    init {
        scope.launch {
            reload
                .flatMapLatest {
                    combine(
                        interactor.observeList(listId).retryProductsLoad(),
                        interactor.observeProducts(listId).retryProductsLoad(),
                    ) { list, products -> LoadedData(list, products) }
                        .catch { handleLoadError(it) }
                }
                .collect { data -> handleLoaded(data.list, data.products) }
        }
    }

    fun update(transform: (ProductsScreenState) -> ProductsScreenState) {
        _screenState.update(transform)
        persistProductsOverlays(savedStateHandle, _screenState.value)
    }

    /** Заново подписывается на данные после ошибки загрузки. */
    fun retry() {
        if (state.listState !is ProductsUiState.Error) return

        isLoadFailed = false
        isListLoaded = false
        list = null
        products = null
        pendingSortMode = null
        pending.clear()
        formVersion++
        update {
            it.copy(
                listState = ProductsUiState.Loading,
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
        val loadedProducts = products
        val nextListState = if (currentList == null) {
            ProductsUiState.Error
        } else if (loadedProducts == null) {
            null
        } else {
            val sortMode = pendingSortMode ?: currentList.sortMode
            val ordered = pending.apply(loadedProducts).sortedFor(sortMode)
            if (ordered.isEmpty()) {
                ProductsUiState.Empty(sortMode = sortMode)
            } else {
                ProductsUiState.Content(items = ordered, sortMode = sortMode)
            }
        }

        if (nextListState != null) {
            update {
                it.copy(
                    listState = nextListState,
                    isMenuOpen = it.isMenuOpen &&
                        (nextListState is ProductsUiState.Content || nextListState is ProductsUiState.Empty),
                )
            }
        }
    }

    fun launch(
        onError: () -> Unit = {},
        block: suspend () -> Unit,
    ): Job = scope.launchWithErrorHandling(
        onFailure = onFailure,
        onError = onError,
        block = block,
    )

    fun handleListIntent(intent: ProductsIntent.ListAction) {
        when (intent) {
            is ProductsIntent.ListAction.ToggleBought -> toggleBought(intent.productId)
            is ProductsIntent.ListAction.SortModeChange -> changeSortMode(intent.sortMode)
            is ProductsIntent.ListAction.Move -> move(intent.from, intent.to)
        }
    }

    private fun toggleBought(productId: Long) {
        val content = state.listState as? ProductsUiState.Content
        val product = content?.items?.firstOrNull { it.id == productId }
        if (product != null) {
            val newValue = !product.isBought
            val operationId = pending.toggleBought(productId, newValue)
            render()
            launch(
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
            is ProductsUiState.Content -> listState.sortMode
            is ProductsUiState.Empty -> listState.sortMode
            else -> return
        }
        if (currentSortMode == sortMode) return

        val previousPendingSortMode = pendingSortMode
        pendingSortMode = sortMode
        render()

        launch(
            onError = {
                if (pendingSortMode == sortMode) {
                    pendingSortMode = previousPendingSortMode
                    render()
                }
            },
        ) {
            interactor.setSortMode(listId, sortMode)
        }
    }

    /** Перемещение приходит один раз на drop; UI держит локальный порядок во время перетаскивания. */
    private fun move(from: Int, to: Int) {
        val content = state.listState as? ProductsUiState.Content ?: return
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

        launch(
            onError = {
                if (pending.clearMove(operationId)) render()
            },
        ) {
            interactor.updateOrder(listId, productIds)
        }
    }

    private fun handleLoaded(valueList: ShoppingList?, valueProducts: List<Product>) {
        list = valueList
        isListLoaded = true
        products = valueProducts
        pending.reconcile(valueProducts)

        if (valueList == null) {
            pendingSortMode = null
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
        }
        render()
    }

    private fun handleLoadError(error: Throwable) {
        isLoadFailed = true
        isListLoaded = false
        list = null
        products = null
        pendingSortMode = null
        pending.clear()
        formVersion++
        update {
            it.copy(
                listState = ProductsUiState.Error,
                form = ProductFormState.Closed,
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            )
        }
        onFailure(error)
    }

    private data class LoadedData(
        val list: ShoppingList?,
        val products: List<Product>,
    )
}
