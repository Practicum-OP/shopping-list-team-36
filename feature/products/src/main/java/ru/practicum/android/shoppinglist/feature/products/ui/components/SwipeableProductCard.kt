package ru.practicum.android.shoppinglist.feature.products.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.core.designsystem.component.SwipeActionButton
import ru.practicum.android.shoppinglist.core.designsystem.component.SwipeActionsBox
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductCardUi
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsIntent
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

/**
 * Карточка товара со свайпом: редактировать и удалить.
 * Пока открыт любой свайп, тап по карточке только закрывает его.
 * Пока открыт диалог удаления этого товара ([isPendingDelete]), карточка остаётся смахнутой до конца.
 */
@Composable
internal fun SwipeableProductCard(
    product: ProductCardUi,
    isSortMode: Boolean,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onIntent: (ProductsIntent) -> Unit,
    isAnyOpen: Boolean,
    onCloseSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    isPendingDelete: Boolean = false,
    isDragging: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val editLabel = stringResource(R.string.products_cd_rename_product)
    val deleteLabel = stringResource(R.string.products_cd_delete_product)

    SwipeActionsBox(
        isOpen = isOpen,
        onOpenChange = onOpenChange,
        onFullSwipe = { onIntent(ProductsIntent.Overlay.DeleteItem(product)) },
        isFullSwipeHeld = isPendingDelete,
        actions = {
            ProductSwipeActions(
                editLabel = editLabel,
                deleteLabel = deleteLabel,
                onEdit = { onIntent(ProductsIntent.Form.EditItem(product.id)) },
                onDelete = { onIntent(ProductsIntent.Overlay.DeleteItem(product)) },
            )
        },
        fullSwipeAction = {
            SwipeActionButton(
                iconRes = DesignSystemR.drawable.ic_trash_24,
                contentDescription = deleteLabel,
                onClick = {},
                isFilled = true,
            )
        },
    ) {
        ProductCard(
            product = product,
            isSortMode = isSortMode,
            onBoughtChange = {
                if (isAnyOpen) {
                    onCloseSwipe()
                } else {
                    onIntent(ProductsIntent.ListAction.ToggleBought(product.id))
                }
            },
            modifier = modifier,
            dragHandleModifier = dragHandleModifier,
            isDragging = isDragging,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onEdit = { onIntent(ProductsIntent.Form.EditItem(product.id)) },
            onDelete = { onIntent(ProductsIntent.Overlay.DeleteItem(product)) },
        )
    }
}

@Composable
private fun ProductSwipeActions(
    editLabel: String,
    deleteLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SwipeActionButton(
        iconRes = DesignSystemR.drawable.ic_content_edit_24,
        contentDescription = editLabel,
        onClick = onEdit,
        circleColor = MaterialTheme.colorScheme.secondaryContainer,
        iconTintColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    SwipeActionButton(
        iconRes = DesignSystemR.drawable.ic_trash_24,
        contentDescription = deleteLabel,
        onClick = onDelete,
        circleColor = MaterialTheme.colorScheme.secondaryContainer,
        iconTintColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    // Кнопки свайпа стоят в 16 dp от края экрана.
    Spacer(Modifier.width(Dimens.screenHorizontalPadding))
}
