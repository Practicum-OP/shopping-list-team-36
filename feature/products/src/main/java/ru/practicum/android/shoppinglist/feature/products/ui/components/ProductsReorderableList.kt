package ru.practicum.android.shoppinglist.feature.products.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import ru.practicum.android.shoppinglist.core.designsystem.component.fabListReservedHeight
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsIntent
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState
import sh.calvin.reorderable.ReorderableItem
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
) {
    val isManual = content.sortMode == SortMode.MANUAL
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    var displayItems by remember { mutableStateOf(content.items) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragFrom by remember { mutableStateOf<Int?>(null) }

    // Во время перетаскивания локальный порядок главнее данных из ViewModel.
    LaunchedEffect(content.items, content.sortMode, draggingId) {
        if (draggingId == null) {
            displayItems = content.items
        }
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
    ) { from, to ->
        if (isManual && from.index != to.index) {
            if (dragFrom == null) {
                dragFrom = from.index
            }
            displayItems = displayItems.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            bottom = fabListReservedHeight(),
        ),
    ) {
        itemsIndexed(
            items = displayItems,
            key = { _, product -> product.id },
        ) { index, product ->
            ReorderableItem(
                state = reorderableState,
                key = product.id,
                enabled = isManual,
            ) { isDragging ->
                val beginDrag = { _: Offset ->
                    draggingId = product.id
                    dragFrom = displayItems.indexOfFirst { it.id == product.id }
                }

                val finishDrag = {
                    val from = dragFrom
                    val draggedId = draggingId
                    if (isManual && from != null && draggedId != null) {
                        val to = displayItems.indexOfFirst { it.id == draggedId }
                        if (to >= 0 && to != from) {
                            onIntent(ProductsIntent.ListAction.Move(from, to))
                        }
                    }
                    draggingId = null
                    dragFrom = null
                }

                ProductCard(
                    product = product,
                    isSortMode = isManual,
                    onBoughtChange = {
                        onIntent(ProductsIntent.ListAction.ToggleBought(product.id))
                    },
                    modifier = Modifier.longPressDraggableHandle(
                        enabled = isManual,
                        onDragStarted = beginDrag,
                        onDragStopped = finishDrag,
                    ),
                    dragHandleModifier = Modifier.draggableHandle(
                        enabled = isManual,
                        onDragStarted = beginDrag,
                        onDragStopped = finishDrag,
                    ),
                    isDragging = isDragging,
                    onMoveUp = if (isManual && index > 0) {
                        {
                            onIntent(
                                ProductsIntent.ListAction.Move(index, index - 1),
                            )
                        }
                    } else {
                        null
                    },
                    onMoveDown = if (isManual && index < displayItems.lastIndex) {
                        {
                            onIntent(
                                ProductsIntent.ListAction.Move(index, index + 1),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
