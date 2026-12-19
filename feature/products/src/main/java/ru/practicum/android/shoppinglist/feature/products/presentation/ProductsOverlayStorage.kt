package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.lifecycle.SavedStateHandle
import ru.practicum.android.shoppinglist.feature.products.presentation.mvi.ProductsScreenState

internal fun restoreProductsScreenState(savedStateHandle: SavedStateHandle): ProductsScreenState =
    ProductsScreenState(
        form = savedStateHandle.get<String>(KEY_FORM)
            ?.let(::productFormStateFromJson)
            ?: ProductFormState.Closed,
        isMenuOpen = savedStateHandle.get<Boolean>(KEY_MENU_OPEN) ?: false,
        dialog = savedStateHandle.get<String>(KEY_DIALOG)
            ?.let(::deleteDialogStateFromJson)
            ?: DeleteDialogState.None,
    )

internal fun persistProductsOverlays(
    savedStateHandle: SavedStateHandle,
    state: ProductsScreenState,
) {
    savedStateHandle[KEY_FORM] = state.form
        .takeUnless { it == ProductFormState.Closed }
        ?.toJson()

    savedStateHandle[KEY_MENU_OPEN] = state.isMenuOpen

    savedStateHandle[KEY_DIALOG] = state.dialog
        .takeUnless { it == DeleteDialogState.None }
        ?.toJson()
}

private const val KEY_FORM = "form"
private const val KEY_MENU_OPEN = "menu_open"
private const val KEY_DIALOG = "dialog"
