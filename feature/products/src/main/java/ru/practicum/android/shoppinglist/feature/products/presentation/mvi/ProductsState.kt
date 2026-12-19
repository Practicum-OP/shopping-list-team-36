package ru.practicum.android.shoppinglist.feature.products.presentation.mvi

import ru.practicum.android.shoppinglist.core.model.Product
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode

/** Единое внутреннее состояние экрана товаров для reducer. */
internal data class ProductsState(
    val listId: Long,
    val screen: ProductsScreenState = ProductsScreenState(),
    val data: ProductsDataState = ProductsDataState(),
    val meta: ProductsMetaState = ProductsMetaState(),
)

internal data class ProductsDataState(
    val list: ShoppingList? = null,
    val products: List<Product>? = null,
    val pendingSortMode: SortMode? = null,
    val isListLoaded: Boolean = false,
    val isLoadFailed: Boolean = false,
)

internal data class ProductsMetaState(
    /** Версия формы: позволяет игнорировать завершение старого сохранения. */
    val formVersion: Long = 0L,
    /** Идёт ли сейчас сохранение формы. */
    val isSaving: Boolean = false,
    /** Следующий id для оптимистичных операций. */
    val nextOperationId: Long = 0L,
    /** productId → id последней операции «куплено» для этого товара. */
    val activeToggleOperationIds: Map<Long, Long> = emptyMap(),
    /** Id актуальной операции смены сортировки. */
    val activeSortOperationId: Long? = null,
    /** Id актуальной операции перемещения товара. */
    val activeMoveOperationId: Long? = null,
)

internal data class ProductsReduction(
    val state: ProductsState,
    val effects: List<ProductsEffect> = emptyList(),
)
