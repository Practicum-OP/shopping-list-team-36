package ru.practicum.android.shoppinglist.feature.products.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import ru.practicum.android.shoppinglist.core.designsystem.component.fabListReservedHeight
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductCardUi
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsIntent
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Список товаров с перетаскиванием в ручном режиме сортировки.
 *
 * Пока идёт перетаскивание, порядок хранится локально: библиотека вызывает
 * перемещение на каждом пересечении строк, а [ProductsIntent.ListAction.Move]
 * отправляется один раз при отпускании, чтобы не писать в БД на каждом шаге.
 */
@Composable
internal fun ProductsReorderableList(
    content: ProductsListState.Content,
    innerPadding: PaddingValues,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
    deletingProductId: Long? = null,
) {
    val isManual = content.sortMode == SortMode.MANUAL
    val listState = rememberLazyListState()
    val dragState = remember { ProductsReorderState(content.items) }
    // Открыт только один свайп; скролл и тап мимо его закрывают
    var openedProductId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(content.items, content.sortMode, dragState.draggingId) {
        dragState.sync(content.items)
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) openedProductId = null
    }

    LaunchedEffect(content.items) {
        if (openedProductId != null && content.items.none { it.id == openedProductId }) {
            openedProductId = null
        }
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
    ) { from, to ->
        if (isManual) {
            dragState.onMove(from.index, to.index)
        }
    }

    ProductsReorderableLazyColumn(
        content = content,
        listState = listState,
        reorderableState = reorderableState,
        dragState = dragState,
        innerPadding = innerPadding,
        onIntent = onIntent,
        openedProductId = openedProductId,
        onProductOpenChange = { productId, isOpen ->
            openedProductId = if (isOpen) {
                productId
            } else {
                openedProductId?.takeUnless { it == productId }
            }
        },
        onCloseSwipe = { openedProductId = null },
        deletingProductId = deletingProductId,
        modifier = modifier,
    )
}

@Composable
private fun ProductsReorderableLazyColumn(
    content: ProductsListState.Content,
    listState: LazyListState,
    reorderableState: ReorderableLazyListState,
    dragState: ProductsReorderState,
    innerPadding: PaddingValues,
    onIntent: (ProductsIntent) -> Unit,
    openedProductId: Long?,
    onProductOpenChange: (Long, Boolean) -> Unit,
    onCloseSwipe: () -> Unit,
    deletingProductId: Long?,
    modifier: Modifier = Modifier,
) {
    val isManual = content.sortMode == SortMode.MANUAL
    val layoutDirection = LocalLayoutDirection.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { onCloseSwipe() } },
        state = listState,
        contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            bottom = fabListReservedHeight(),
        ),
    ) {
        itemsIndexed(
            items = dragState.displayItems,
            key = { _, product -> product.id },
        ) { index, product ->
            ReorderableProductRow(
                product = product,
                index = index,
                isManual = isManual,
                reorderableState = reorderableState,
                dragState = dragState,
                onIntent = onIntent,
                isOpen = openedProductId == product.id,
                isAnyOpen = openedProductId != null,
                onOpenChange = { isOpen -> onProductOpenChange(product.id, isOpen) },
                onCloseSwipe = onCloseSwipe,
                isPendingDelete = product.id == deletingProductId,
            )
        }
    }
}

@Composable
private fun LazyItemScope.ReorderableProductRow(
    product: ProductCardUi,
    index: Int,
    isManual: Boolean,
    reorderableState: ReorderableLazyListState,
    dragState: ProductsReorderState,
    onIntent: (ProductsIntent) -> Unit,
    isOpen: Boolean,
    isAnyOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onCloseSwipe: () -> Unit,
    isPendingDelete: Boolean,
) {
    val onDragStopped = {
        dragState.finishDrag(isManual) { from, to ->
            onIntent(ProductsIntent.ListAction.Move(from, to))
        }
    }
    val onDragStarted: (Offset) -> Unit = {
        onCloseSwipe()
        dragState.beginDrag(product.id)
    }

    ReorderableItem(
        state = reorderableState,
        key = product.id,
        enabled = isManual,
    ) { isDragging ->
        SwipeableProductCard(
            product = product,
            isSortMode = isManual,
            isOpen = isOpen,
            onOpenChange = onOpenChange,
            onIntent = { intent ->
                onCloseSwipe()
                onIntent(intent)
            },
            isAnyOpen = isAnyOpen,
            onCloseSwipe = onCloseSwipe,
            isPendingDelete = isPendingDelete,
            modifier = Modifier.longPressDraggableHandle(
                enabled = isManual,
                onDragStarted = onDragStarted,
                onDragStopped = onDragStopped,
            ),
            dragHandleModifier = Modifier.draggableHandle(
                enabled = isManual,
                onDragStarted = onDragStarted,
                onDragStopped = onDragStopped,
            ),
            isDragging = isDragging,
            onMoveUp = moveUpAction(index, isManual, onIntent),
            onMoveDown = moveDownAction(index, isManual, dragState, onIntent),
        )
    }
}

private fun moveUpAction(
    index: Int,
    isManual: Boolean,
    onIntent: (ProductsIntent) -> Unit,
): (() -> Unit)? = if (isManual && index > 0) {
    {
        onIntent(ProductsIntent.ListAction.Move(index, index - 1))
    }
} else {
    null
}

private fun moveDownAction(
    index: Int,
    isManual: Boolean,
    dragState: ProductsReorderState,
    onIntent: (ProductsIntent) -> Unit,
): (() -> Unit)? = if (isManual && index < dragState.displayItems.lastIndex) {
    {
        onIntent(ProductsIntent.ListAction.Move(index, index + 1))
    }
} else {
    null
}

/** Локальный порядок и позиция перетаскиваемого товара на время drag. */
@Stable
private class ProductsReorderState(initialItems: List<ProductCardUi>) {

    var displayItems by mutableStateOf(initialItems)
        private set

    var draggingId by mutableStateOf<Long?>(null)
        private set

    private var dragFrom by mutableStateOf<Int?>(null)

    fun sync(items: List<ProductCardUi>) {
        if (draggingId == null) {
            displayItems = items
        }
    }

    fun beginDrag(productId: Long) {
        draggingId = productId
        dragFrom = displayItems.indexOfFirst { it.id == productId }
    }

    fun onMove(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        if (dragFrom == null) {
            dragFrom = fromIndex
        }
        displayItems = displayItems.toMutableList().apply {
            add(toIndex, removeAt(fromIndex))
        }
    }

    fun finishDrag(
        isManual: Boolean,
        onMove: (from: Int, to: Int) -> Unit,
    ) {
        val from = dragFrom
        val draggedId = draggingId
        val to = displayItems.indexOfFirst { it.id == draggedId }
        if (isManual && from != null && to >= 0) {
            if (to != from) {
                onMove(from, to)
            }
        }
        draggingId = null
        dragFrom = null
    }
}
