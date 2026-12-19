package ru.practicum.android.shoppinglist.feature.products.presentation.mvi.reducer

import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.presentation.DeleteDialogState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsEffect
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsReduction
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsUiState
import ru.practicum.android.shoppinglist.feature.products.presentation.sortedFor

internal fun toggleBought(
    state: ProductsState,
    productId: Long,
): ProductsReduction {
    val content = state.screen.listState as? ProductsUiState.Content
    val product = content?.items?.firstOrNull { it.id == productId }
    if (product == null) return ProductsReduction(state)

    val previousValue = product.isBought
    val newValue = !previousValue
    val operationId = state.meta.nextOperationId + 1
    val updated = setBoughtState(state, productId, newValue)
    return ProductsReduction(
        state = updated.copy(
            meta = updated.meta.copy(
                nextOperationId = operationId,
                activeToggleOperationIds = updated.meta.activeToggleOperationIds + (productId to operationId),
            ),
        ),
        effects = listOf(
            ProductsEffect.SetBought(
                productId = productId,
                value = newValue,
                previousValue = previousValue,
                operationId = operationId,
            ),
        ),
    )
}

internal fun changeSortMode(
    state: ProductsState,
    sortMode: SortMode,
): ProductsReduction {
    val closed = state.copy(screen = state.screen.copy(isMenuOpen = false))
    val currentSortMode = when (val listState = closed.screen.listState) {
        is ProductsUiState.Content -> listState.sortMode
        is ProductsUiState.Empty -> listState.sortMode
        else -> null
    }
    if (currentSortMode == null || currentSortMode == sortMode) return ProductsReduction(closed)

    val previousPendingSortMode = closed.data.pendingSortMode
    val operationId = state.meta.nextOperationId + 1
    val sorting = closed.copy(
        data = closed.data.copy(pendingSortMode = sortMode),
        meta = closed.meta.copy(
            nextOperationId = operationId,
            activeSortOperationId = operationId,
        ),
    )
    return ProductsReduction(
        state = recomputeScreen(sorting),
        effects = listOf(
            ProductsEffect.SetSortMode(
                listId = state.listId,
                sortMode = sortMode,
                previousPendingSortMode = previousPendingSortMode,
                operationId = operationId,
            ),
        ),
    )
}

internal fun moveProduct(
    state: ProductsState,
    from: Int,
    to: Int,
): ProductsReduction {
    val content = state.screen.listState as? ProductsUiState.Content
    return if (content == null) {
        ProductsReduction(state)
    } else {
        val isManualSort = content.sortMode == SortMode.MANUAL
        val areIndicesValid = from in content.items.indices &&
            to in content.items.indices &&
            from != to
        if (!isManualSort || !areIndicesValid) {
            ProductsReduction(state)
        } else {
            val previousProducts = state.data.products
            val operationId = state.meta.nextOperationId + 1
            val reordered = content.items.toMutableList()
                .apply { add(to, removeAt(from)) }
                .mapIndexed { index, product -> product.copy(position = index) }
            ProductsReduction(
                state = state.copy(
                    data = state.data.copy(products = reordered),
                    screen = state.screen.copy(
                        listState = content.copy(items = reordered),
                    ),
                    meta = state.meta.copy(
                        nextOperationId = operationId,
                        activeMoveOperationId = operationId,
                    ),
                ),
                effects = listOf(
                    ProductsEffect.UpdateOrder(
                        listId = state.listId,
                        productIds = reordered.map { it.id },
                        previousProducts = previousProducts,
                        operationId = operationId,
                    ),
                ),
            )
        }
    }
}

internal fun handleListLoaded(
    state: ProductsState,
    list: ShoppingList?,
): ProductsReduction {
    val listSortMode = list?.sortMode
    val pendingSortMode = when {
        list == null -> null
        state.data.pendingSortMode == listSortMode -> null
        else -> state.data.pendingSortMode
    }
    val loaded = state.copy(
        data = state.data.copy(
            list = list,
            isListLoaded = true,
            pendingSortMode = pendingSortMode,
        ),
        meta = state.meta.copy(
            activeSortOperationId = if (pendingSortMode == null) null else state.meta.activeSortOperationId,
            activeToggleOperationIds = if (list == null) emptyMap() else state.meta.activeToggleOperationIds,
            activeMoveOperationId = if (list == null) null else state.meta.activeMoveOperationId,
        ),
    )
    val prepared = if (list == null) {
        loaded.copy(
            screen = loaded.screen.copy(
                form = ProductFormState.Closed,
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            ),
            meta = loaded.meta.copy(formVersion = loaded.meta.formVersion + 1),
        )
    } else {
        loaded
    }
    return ProductsReduction(recomputeScreen(prepared))
}

internal fun recomputeScreen(state: ProductsState): ProductsState {
    if (state.data.isLoadFailed || !state.data.isListLoaded) return state

    val list = state.data.list
    val products = state.data.products
    val nextListState = if (list == null) {
        ProductsUiState.Error
    } else if (products == null) {
        null
    } else {
        val sortMode = state.data.pendingSortMode ?: list.sortMode
        val ordered = products.sortedFor(sortMode)
        if (ordered.isEmpty()) {
            ProductsUiState.Empty(sortMode = sortMode)
        } else {
            ProductsUiState.Content(items = ordered, sortMode = sortMode)
        }
    }

    return if (nextListState == null) {
        state
    } else {
        val content = nextListState as? ProductsUiState.Content
        val nextDialog = when (val dialog = state.screen.dialog) {
            is DeleteDialogState.DeleteItem -> {
                val itemStillExists = content?.items?.any { it.id == dialog.productId } == true
                if (itemStillExists) dialog else DeleteDialogState.None
            }

            else -> dialog
        }
        state.copy(
            screen = state.screen.copy(
                listState = nextListState,
                isMenuOpen = state.screen.isMenuOpen &&
                    (nextListState is ProductsUiState.Content || nextListState is ProductsUiState.Empty),
                dialog = nextDialog,
            ),
        )
    }
}

internal fun setBoughtState(
    state: ProductsState,
    productId: Long,
    isBought: Boolean,
): ProductsState = state.copy(
    data = state.data.copy(
        products = state.data.products?.map { product ->
            if (product.id == productId) product.copy(isBought = isBought) else product
        },
    ),
    screen = state.screen.copy(
        listState = when (val listState = state.screen.listState) {
            is ProductsUiState.Content -> listState.copy(
                items = listState.items.map { product ->
                    if (product.id == productId) {
                        product.copy(isBought = isBought)
                    } else {
                        product
                    }
                },
            )

            else -> listState
        },
    ),
)
