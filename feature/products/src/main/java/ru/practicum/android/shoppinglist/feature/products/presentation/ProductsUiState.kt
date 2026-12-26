package ru.practicum.android.shoppinglist.feature.products.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.practicum.android.shoppinglist.core.model.MeasureUnit
import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.SortMode
import java.math.BigDecimal

sealed interface ProductsListState {
    data object Loading : ProductsListState
    data class Empty(val sortMode: SortMode) : ProductsListState
    @Immutable
    data class Content(
        val items: List<ProductCardUi>,
        val sortMode: SortMode,
    ) : ProductsListState

    data object Error : ProductsListState
}

/**
 * Единственное состояние экрана товаров.
 *
 * Содержит состояние списка и все оверлеи, чтобы UI получал согласованный
 * снимок экрана из одного StateFlow.
 */
data class ProductsUiState(
    val listTitle: String = "",
    val listState: ProductsListState = ProductsListState.Loading,
    val form: ProductFormState = ProductFormState.Closed,
    val isMenuOpen: Boolean = false,
    val dialog: DeleteDialogState = DeleteDialogState.None,
)

/** Открытая форма товара. Хранится в SavedStateHandle как JSON-строка. */
@Serializable
sealed interface ProductFormState {
    @Serializable
    data object Closed : ProductFormState

    @Serializable
    data class Add(val draft: ProductDraft) : ProductFormState

    @Serializable
    data class Edit(val itemId: Long, val draft: ProductDraft) : ProductFormState
}

@Serializable
data class ProductDraft(
    val name: String = "",
    val quantity: String = "1",
    val unit: MeasureUnit? = null,
) {
    companion object {
        fun from(product: Product): ProductDraft = ProductDraft(
            name = product.name,
            quantity = BigDecimal.valueOf(product.quantity)
                .stripTrailingZeros()
                .toPlainString(),
            unit = product.unit,
        )
    }
}

internal fun ProductDraft.parseQuantity(): Double? {
    val value = quantity.trim().replace(',', '.')
    if (value.isEmpty()) return 1.0
    return value.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}

internal fun ProductFormState.toJson(): String =
    Json.encodeToString<ProductFormState>(this)

/** null, если сохранённое значение не удалось прочитать. */
internal fun productFormStateFromJson(json: String): ProductFormState? =
    runCatching { Json.decodeFromString<ProductFormState>(json) }.getOrNull()

/** Открытый диалог удаления. Хранится в SavedStateHandle как JSON-строка. */
@Serializable
sealed interface DeleteDialogState {
    @Serializable
    data object None : DeleteDialogState

    @Serializable
    data object DeleteAll : DeleteDialogState

    @Serializable
    data class DeleteItem(val productId: Long, val title: String) : DeleteDialogState

    @Serializable
    data object DeleteBought : DeleteDialogState
}

internal fun DeleteDialogState.toJson(): String = Json.encodeToString<DeleteDialogState>(this)

/** null, если сохранённое значение не удалось прочитать. */
internal fun deleteDialogStateFromJson(json: String): DeleteDialogState? =
    runCatching { Json.decodeFromString<DeleteDialogState>(json) }.getOrNull()

internal fun restoreProductsUiState(savedStateHandle: SavedStateHandle): ProductsUiState =
    ProductsUiState(
        listTitle = savedStateHandle.get<String>(KEY_LIST_TITLE) ?: "",
        form = savedStateHandle.get<String>(KEY_FORM)
            ?.let(::productFormStateFromJson)
            ?: ProductFormState.Closed,
        isMenuOpen = savedStateHandle.get<Boolean>(KEY_MENU_OPEN) ?: false,
        dialog = savedStateHandle.get<String>(KEY_DIALOG)
            ?.let(::deleteDialogStateFromJson)
            ?: DeleteDialogState.None,
    )

internal fun persistProductsUiState(
    savedStateHandle: SavedStateHandle,
    state: ProductsUiState,
) {
    savedStateHandle[KEY_LIST_TITLE] = state.listTitle

    savedStateHandle[KEY_FORM] = state.form
        .takeUnless { it == ProductFormState.Closed }
        ?.toJson()

    savedStateHandle[KEY_MENU_OPEN] = state.isMenuOpen

    savedStateHandle[KEY_DIALOG] = state.dialog
        .takeUnless { it == DeleteDialogState.None }
        ?.toJson()
}

private const val KEY_LIST_TITLE = "list_title"
private const val KEY_FORM = "form"
private const val KEY_MENU_OPEN = "menu_open"
private const val KEY_DIALOG = "dialog"
