package ru.practicum.android.shoppinglist.feature.products.presentation.mvi.reducer

import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductOperation
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsEffect
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsReduction
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsState

internal fun handleSaveFinished(
    state: ProductsState,
    version: Long,
    success: Boolean,
): ProductsReduction {
    val cleared = state.copy(meta = state.meta.copy(isSaving = false))
    val isCurrentForm = version == state.meta.formVersion
    return when {
        success && isCurrentForm -> ProductsReduction(
            cleared.copy(
                screen = cleared.screen.copy(form = ProductFormState.Closed),
                meta = cleared.meta.copy(formVersion = cleared.meta.formVersion + 1),
            ),
        )

        success -> ProductsReduction(cleared)

        isCurrentForm -> ProductsReduction(
            state = cleared,
            effects = listOf(ProductsEffect.ShowValidationError),
        )

        else -> ProductsReduction(cleared)
    }
}

internal fun handleOperationFailed(
    state: ProductsState,
    operation: ProductOperation,
): ProductsReduction = when (operation) {
    is ProductOperation.ToggleBought -> handleToggleFailed(state, operation)
    is ProductOperation.SortModeChange -> handleSortFailed(state, operation)
    is ProductOperation.Move -> handleMoveFailed(state, operation)

    ProductOperation.Delete -> ProductsReduction(
        state = state,
        effects = listOf(ProductsEffect.ShowError),
    )

    ProductOperation.Save -> ProductsReduction(
        state = state.copy(meta = state.meta.copy(isSaving = false)),
        effects = listOf(ProductsEffect.ShowError),
    )
}

private fun handleToggleFailed(
    state: ProductsState,
    operation: ProductOperation.ToggleBought,
): ProductsReduction {
    val isCurrentOperation = state.meta.activeToggleOperationIds[operation.productId] == operation.operationId
    val updatedState = if (isCurrentOperation) {
        val rolledBack = setBoughtState(state, operation.productId, operation.previousValue)
        rolledBack.copy(
            meta = rolledBack.meta.copy(
                activeToggleOperationIds = rolledBack.meta.activeToggleOperationIds - operation.productId,
            ),
        )
    } else {
        state
    }
    return ProductsReduction(
        state = updatedState,
        effects = listOf(ProductsEffect.ShowError),
    )
}

private fun handleSortFailed(
    state: ProductsState,
    operation: ProductOperation.SortModeChange,
): ProductsReduction {
    val isCurrentOperation = state.meta.activeSortOperationId == operation.operationId
    val updatedState = if (isCurrentOperation) {
        recomputeScreen(
            state.copy(
                data = state.data.copy(pendingSortMode = operation.previousPendingSortMode),
                meta = state.meta.copy(activeSortOperationId = null),
            ),
        )
    } else {
        state
    }
    return ProductsReduction(
        state = updatedState,
        effects = listOf(ProductsEffect.ShowError),
    )
}

private fun handleMoveFailed(
    state: ProductsState,
    operation: ProductOperation.Move,
): ProductsReduction {
    val isCurrentOperation = state.meta.activeMoveOperationId == operation.operationId
    val updatedState = if (isCurrentOperation) {
        recomputeScreen(
            state.copy(
                data = state.data.copy(products = operation.previousProducts),
                meta = state.meta.copy(activeMoveOperationId = null),
            ),
        )
    } else {
        state
    }
    return ProductsReduction(
        state = updatedState,
        effects = listOf(ProductsEffect.ShowError),
    )
}
