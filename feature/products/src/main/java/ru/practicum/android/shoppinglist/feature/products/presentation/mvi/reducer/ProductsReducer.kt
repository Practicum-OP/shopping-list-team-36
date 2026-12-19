package ru.practicum.android.shoppinglist.feature.products.presentation.mvi.reducer

import ru.practicum.android.shoppinglist.feature.products.presentation.DeleteDialogState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsAction
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsEffect
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsIntent
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsReduction
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsUiState

internal fun reduceProducts(
    state: ProductsState,
    action: ProductsAction,
): ProductsReduction = when (action) {
    is ProductsAction.Ui -> {
        when (val intent = action.intent) {
            is ProductsIntent.Form -> reduceForm(state, intent)
            is ProductsIntent.List -> reduceList(state, intent)
            is ProductsIntent.Overlay -> reduceOverlay(state, intent)
        }
    }

    is ProductsAction.Data -> reduceData(state, action)
    is ProductsAction.Result -> reduceResult(state, action)
}

internal fun reduceForm(
    state: ProductsState,
    intent: ProductsIntent.Form,
): ProductsReduction = when (intent) {
    ProductsIntent.Form.AddClick -> openAddForm(state)
    is ProductsIntent.Form.EditItem -> openEditForm(state, intent.productId)
    is ProductsIntent.Form.ChangeDraft -> changeDraft(state, intent.draft)
    ProductsIntent.Form.DismissForm -> ProductsReduction(
        state.copy(
            screen = state.screen.copy(form = ProductFormState.Closed),
            meta = state.meta.copy(formVersion = state.meta.formVersion + 1),
        ),
    )

    ProductsIntent.Form.Save -> saveForm(state)
}

internal fun reduceList(
    state: ProductsState,
    intent: ProductsIntent.List,
): ProductsReduction = when (intent) {
    is ProductsIntent.List.ToggleBought -> toggleBought(state, intent.productId)
    is ProductsIntent.List.SortModeChange -> changeSortMode(state, intent.sortMode)
    is ProductsIntent.List.Move -> moveProduct(state, intent.from, intent.to)
}

internal fun reduceOverlay(
    state: ProductsState,
    intent: ProductsIntent.Overlay,
): ProductsReduction = when (intent) {
    ProductsIntent.Overlay.MenuClick -> toggleMenu(state)
    ProductsIntent.Overlay.DismissMenu -> ProductsReduction(
        state.copy(screen = state.screen.copy(isMenuOpen = false)),
    )

    ProductsIntent.Overlay.DeleteAll -> ProductsReduction(
        openDeleteDialog(state, DeleteDialogState.DeleteAll),
    )

    ProductsIntent.Overlay.DeleteBought -> ProductsReduction(
        openDeleteDialog(state, DeleteDialogState.DeleteBought),
    )

    is ProductsIntent.Overlay.DeleteItem -> ProductsReduction(
        openDeleteDialog(state, DeleteDialogState.DeleteItem(intent.productId)),
    )

    ProductsIntent.Overlay.ConfirmDelete -> confirmDelete(state)
    ProductsIntent.Overlay.DismissDialog -> ProductsReduction(
        state.copy(screen = state.screen.copy(dialog = DeleteDialogState.None)),
    )
}

internal fun reduceData(
    state: ProductsState,
    action: ProductsAction.Data,
): ProductsReduction = when (action) {
    is ProductsAction.Data.ListLoaded -> handleListLoaded(state, action.value)
    is ProductsAction.Data.ProductsLoaded -> {
        val productsState = state.copy(
            data = state.data.copy(products = action.value),
            meta = state.meta.copy(
                activeToggleOperationIds = emptyMap(),
                activeMoveOperationId = null,
            ),
        )
        ProductsReduction(recomputeScreen(productsState))
    }

    ProductsAction.Data.LoadFailed -> ProductsReduction(
        state = state.copy(
            data = state.data.copy(
                pendingSortMode = null,
                isLoadFailed = true,
            ),
            screen = state.screen.copy(
                listState = ProductsUiState.Error,
                form = ProductFormState.Closed,
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            ),
            meta = state.meta.copy(
                formVersion = state.meta.formVersion + 1,
                activeToggleOperationIds = emptyMap(),
                activeSortOperationId = null,
                activeMoveOperationId = null,
            ),
        ),
        effects = listOf(ProductsEffect.ShowError),
    )
}

internal fun reduceResult(
    state: ProductsState,
    action: ProductsAction.Result,
): ProductsReduction = when (action) {
    is ProductsAction.Result.SaveFinished -> handleSaveFinished(
        state = state,
        version = action.version,
        success = action.success,
    )

    is ProductsAction.Result.OperationFailed -> handleOperationFailed(state, action.operation)
}

internal fun toggleMenu(state: ProductsState): ProductsReduction {
    val canShowMenu = state.screen.listState is ProductsUiState.Content ||
        state.screen.listState is ProductsUiState.Empty
    if (!canShowMenu || state.screen.form != ProductFormState.Closed) return ProductsReduction(state)

    return ProductsReduction(
        state.copy(
            screen = state.screen.copy(
                isMenuOpen = !state.screen.isMenuOpen,
                dialog = DeleteDialogState.None,
            ),
        ),
    )
}

internal fun openDeleteDialog(
    state: ProductsState,
    target: DeleteDialogState,
): ProductsState {
    val content = state.screen.listState as? ProductsUiState.Content
    val itemMissing = target is DeleteDialogState.DeleteItem &&
        content?.items?.any { it.id == target.productId } != true
    return if (content == null || itemMissing) {
        state
    } else {
        state.copy(
            screen = state.screen.copy(
                isMenuOpen = false,
                form = ProductFormState.Closed,
                dialog = target,
            ),
            meta = state.meta.copy(formVersion = state.meta.formVersion + 1),
        )
    }
}

internal fun confirmDelete(state: ProductsState): ProductsReduction {
    return when (val dialog = state.screen.dialog) {
        DeleteDialogState.None -> ProductsReduction(state)

        DeleteDialogState.DeleteAll -> ProductsReduction(
            state = state.copy(screen = state.screen.copy(dialog = DeleteDialogState.None)),
            effects = listOf(ProductsEffect.DeleteAllProducts(state.listId)),
        )

        DeleteDialogState.DeleteBought -> ProductsReduction(
            state = state.copy(screen = state.screen.copy(dialog = DeleteDialogState.None)),
            effects = listOf(ProductsEffect.DeleteBoughtProducts(state.listId)),
        )

        is DeleteDialogState.DeleteItem -> ProductsReduction(
            state = state.copy(screen = state.screen.copy(dialog = DeleteDialogState.None)),
            effects = listOf(ProductsEffect.DeleteProduct(dialog.productId)),
        )
    }
}

