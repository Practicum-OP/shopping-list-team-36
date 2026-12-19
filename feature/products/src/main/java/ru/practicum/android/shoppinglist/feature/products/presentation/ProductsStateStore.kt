package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.domain.interactor.ProductsInteractor

/** Состояние экрана товаров, наблюдение за данными и действия со списком. */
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

    var list: ShoppingList? = null
    var isListLoaded = false
    var isLoadFailed = false
    var products: List<Product>? = null
    var pendingSortMode: SortMode? = null
    var formVersion = 0L

    init {
        scope.launch {
            interactor.observeList(listId)
                .retryProductsLoad()
                .catch { handleLoadError(it) }
                .collect { handleList(it) }
        }
        scope.launch {
            interactor.observeProducts(listId)
                .retryProductsLoad()
                .catch { handleLoadError(it) }
                .collect { value ->
                    products = value
                    render()
                }
        }
    }

    fun update(transform: (ProductsScreenState) -> ProductsScreenState) {
        _screenState.update(transform)
        persistProductsOverlays(savedStateHandle, _screenState.value)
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
            val ordered = loadedProducts.sortedFor(sortMode)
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

    fun handleListIntent(intent: ProductsIntent.List) {
        when (intent) {
            is ProductsIntent.List.ToggleBought -> {
                val content = state.listState as? ProductsUiState.Content
                val product = content?.items?.firstOrNull { it.id == intent.productId }
                if (product != null) {
                    val previousValue = product.isBought
                    val newValue = !previousValue
                    setBoughtLocally(intent.productId, newValue)
                    launch(
                        onError = { setBoughtLocally(intent.productId, previousValue) },
                    ) {
                        interactor.setBought(intent.productId, newValue)
                    }
                }
            }

            is ProductsIntent.List.SortModeChange -> changeSortMode(intent.sortMode)
            is ProductsIntent.List.Move -> move(intent.from, intent.to)
        }
    }

    private fun setBoughtLocally(productId: Long, isBought: Boolean) {
        products = products?.map { product ->
            if (product.id == productId) product.copy(isBought = isBought) else product
        }
        update { state ->
            val content = state.listState as? ProductsUiState.Content
                ?: return@update state
            state.copy(
                listState = content.copy(
                    items = content.items.map { product ->
                        if (product.id == productId) {
                            product.copy(isBought = isBought)
                        } else {
                            product
                        }
                    },
                ),
            )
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
                pendingSortMode = previousPendingSortMode
                render()
            },
        ) {
            interactor.setSortMode(listId, sortMode)
        }
    }

    private fun move(from: Int, to: Int) {
        val content = state.listState as? ProductsUiState.Content ?: return
        val isManualSort = content.sortMode == SortMode.MANUAL
        val areIndicesValid = from in content.items.indices &&
            to in content.items.indices &&
            from != to
        if (!isManualSort || !areIndicesValid) return

        val previousProducts = products
        val reordered = content.items.toMutableList()
            .apply { add(to, removeAt(from)) }
            .mapIndexed { index, product -> product.copy(position = index) }

        products = reordered
        update { currentState ->
            val current = currentState.listState as? ProductsUiState.Content
                ?: return@update currentState
            currentState.copy(listState = current.copy(items = reordered))
        }

        launch(
            onError = {
                products = previousProducts
                render()
            },
        ) {
            interactor.updateOrder(listId, reordered.map { it.id })
        }
    }

    private fun handleList(value: ShoppingList?) {
        list = value
        isListLoaded = true

        if (value == null) {
            pendingSortMode = null
            formVersion++
            update {
                it.copy(
                    form = ProductFormState.Closed,
                    isMenuOpen = false,
                    dialog = DeleteDialogState.None,
                )
            }
        } else if (pendingSortMode == value.sortMode) {
            pendingSortMode = null
        }
        render()
    }

    private fun handleLoadError(error: Throwable) {
        isLoadFailed = true
        pendingSortMode = null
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
}
