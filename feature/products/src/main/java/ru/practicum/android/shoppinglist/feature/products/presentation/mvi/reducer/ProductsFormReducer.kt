package ru.practicum.android.shoppinglist.feature.products.presentation.mvi.reducer

import ru.practicum.android.shoppinglist.feature.products.presentation.DeleteDialogState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductDraft
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState
import ru.practicum.android.shoppinglist.feature.products.presentation.parseQuantity
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsEffect
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsReduction
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsState
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsUiState

internal fun openAddForm(state: ProductsState): ProductsReduction {
    if (state.data.list == null || state.data.isLoadFailed) return ProductsReduction(state)

    return ProductsReduction(
        state.copy(
            screen = state.screen.copy(
                form = ProductFormState.Add(ProductDraft()),
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            ),
            meta = state.meta.copy(formVersion = state.meta.formVersion + 1),
        ),
    )
}

internal fun openEditForm(
    state: ProductsState,
    productId: Long,
): ProductsReduction {
    val content = state.screen.listState as? ProductsUiState.Content
    val product = content?.items?.firstOrNull { it.id == productId }
    if (product == null) return ProductsReduction(state)

    return ProductsReduction(
        state.copy(
            screen = state.screen.copy(
                form = ProductFormState.Edit(
                    itemId = product.id,
                    draft = ProductDraft.from(product),
                ),
                isMenuOpen = false,
                dialog = DeleteDialogState.None,
            ),
            meta = state.meta.copy(formVersion = state.meta.formVersion + 1),
        ),
    )
}

internal fun changeDraft(
    state: ProductsState,
    draft: ProductDraft,
): ProductsReduction {
    val screen = when (val form = state.screen.form) {
        is ProductFormState.Add -> state.screen.copy(form = form.copy(draft = draft))
        is ProductFormState.Edit -> state.screen.copy(form = form.copy(draft = draft))
        ProductFormState.Closed -> state.screen
    }
    return ProductsReduction(state.copy(screen = screen))
}

internal fun saveForm(state: ProductsState): ProductsReduction {
    val form = state.screen.form
    if (state.meta.isSaving || form == ProductFormState.Closed) return ProductsReduction(state)

    val version = state.meta.formVersion + 1
    val versioned = state.copy(meta = state.meta.copy(formVersion = version))
    return when (form) {
        is ProductFormState.Add -> saveNewForm(versioned, version, form)
        is ProductFormState.Edit -> saveEditForm(versioned, version, form)
        ProductFormState.Closed -> ProductsReduction(versioned)
    }
}

private fun saveNewForm(
    state: ProductsState,
    version: Long,
    form: ProductFormState.Add,
): ProductsReduction {
    val quantity = form.draft.parseQuantity()
        ?: return ProductsReduction(
            state = state,
            effects = listOf(ProductsEffect.ShowValidationError),
        )

    return ProductsReduction(
        state = state.copy(meta = state.meta.copy(isSaving = true)),
        effects = listOf(
            ProductsEffect.AddProduct(
                version = version,
                listId = state.listId,
                name = form.draft.name,
                quantity = quantity,
                unit = form.draft.unit,
            ),
        ),
    )
}

private fun saveEditForm(
    state: ProductsState,
    version: Long,
    form: ProductFormState.Edit,
): ProductsReduction {
    val original = (state.screen.listState as? ProductsUiState.Content)
        ?.items
        ?.firstOrNull { it.id == form.itemId }
    val quantity = form.draft.parseQuantity()

    return when {
        original == null -> ProductsReduction(
            state.copy(
                screen = state.screen.copy(form = ProductFormState.Closed),
                meta = state.meta.copy(formVersion = version + 1),
            ),
        )

        quantity == null -> ProductsReduction(
            state = state,
            effects = listOf(ProductsEffect.ShowValidationError),
        )

        else -> ProductsReduction(
            state = state.copy(meta = state.meta.copy(isSaving = true)),
            effects = listOf(
                ProductsEffect.UpdateProduct(
                    version = version,
                    product = original.copy(
                        name = form.draft.name,
                        quantity = quantity,
                        unit = form.draft.unit,
                    ),
                ),
            ),
        )
    }
}
