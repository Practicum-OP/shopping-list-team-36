package ru.practicum.android.shoppinglist.feature.products.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListColors
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductCardUi
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

private const val DRAGGED_SURFACE_ALPHA = 0.16f

/**
 * Карточка товара в списке покупок.
 *
 * Разметка не зависит от свайпа и перетаскивания: обёртки свайпа
 * и drag-and-drop располагаются снаружи, а модификатор ручки
 * передаётся через [dragHandleModifier].
 *
 * В обычном состоянии разделительная полоса входит в карточку
 * и прокручивается вместе со списком. При перетаскивании она
 * заменяется прозрачным отступом той же высоты, а список рисует
 * полосу на месте слота, поэтому полоса не перемещается вместе
 * с карточкой.
 *
 * @param product готовые к отображению данные товара.
 * @param isSortMode включён ли режим пользовательской сортировки.
 * @param onBoughtChange вызывается при переключении чекбокса.
 * @param modifier внешний модификатор.
 * @param dragHandleModifier модификатор для ручки перетаскивания.
 * @param isDragging признак перетаскивания: добавляет фон и тень
 * поднятой строки.
 * @param onMoveUp действие «Переместить выше» для TalkBack;
 * `null`, если действие недоступно.
 * @param onMoveDown действие «Переместить ниже» для TalkBack;
 * `null`, если действие недоступно.
 * @param onEdit действие «Редактировать» для TalkBack; `null`, если свайп недоступен.
 * @param onDelete действие «Удалить» для TalkBack; `null`, если свайп недоступен.
 *
 * Вне режима сортировки колбэки можно не передавать.
 */
@Composable
internal fun ProductCard(
    product: ProductCardUi,
    isSortMode: Boolean,
    onBoughtChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    isDragging: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardModifier = Modifier.productCardSurface(
        isDragging = isDragging,
        surface = colorScheme.surface,
        onSurface = colorScheme.onSurface,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(cardModifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.productCardMinHeight)
                .padding(horizontal = Dimens.spacing4),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProductCheckbox(
                isBought = product.isBought,
                productName = product.name,
                onBoughtChange = onBoughtChange,
            )

            ProductTextContent(
                name = product.name,
                quantity = product.quantity,
                isBought = product.isBought,
                onMoveUp = onMoveUp.takeIf { isSortMode },
                onMoveDown = onMoveDown.takeIf { isSortMode },
                onEdit = onEdit,
                onDelete = onDelete,
                modifier = Modifier.weight(1f),
            )

            if (isSortMode) {
                ProductDragHandle(modifier = dragHandleModifier)
            }
        }

        if (isDragging) {
            Spacer(modifier = Modifier.height(Dimens.productCardDividerThickness))
        } else {
            HorizontalDivider(
                thickness = Dimens.productCardDividerThickness,
                color = MaterialTheme.shoppingListColors.dividerProduct,
            )
        }
    }
}

private fun Modifier.productCardSurface(
    isDragging: Boolean,
    surface: Color,
    onSurface: Color,
): Modifier = if (isDragging) {
    val draggedSurface = onSurface
        .copy(alpha = DRAGGED_SURFACE_ALPHA)
        .compositeOver(surface)
    shadow(
        elevation = Dimens.productCardDraggedElevation,
        shape = RectangleShape,
        clip = false,
    ).background(draggedSurface)
} else {
    background(surface)
}

@Composable
private fun ProductCheckbox(
    isBought: Boolean,
    productName: String,
    onBoughtChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = if (isBought) {
        DesignSystemR.drawable.ic_check_circle_on_24
    } else {
        DesignSystemR.drawable.ic_check_circle_off_24
    }
    val tint = if (isBought) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val description = stringResource(R.string.products_cd_buy_product, productName)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(Dimens.iconButtonSize)
            .clip(CircleShape)
            .toggleable(
                value = isBought,
                interactionSource = interactionSource,
                indication = ripple(color = tint),
                role = Role.Checkbox,
                onValueChange = onBoughtChange,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconSize),
            tint = tint,
        )
    }
}

@Composable
private fun ProductTextContent(
    name: String,
    quantity: String?,
    isBought: Boolean,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val moveDown = onMoveDown
    val moveUpLabel = if (onMoveUp != null) stringResource(R.string.products_action_move_up) else null
    val moveDownLabel = if (moveDown != null) {
        stringResource(R.string.products_action_move_down)
    } else {
        null
    }
    val editLabel = if (onEdit != null) stringResource(R.string.products_cd_rename_product) else null
    val deleteLabel = if (onDelete != null) stringResource(R.string.products_cd_delete_product) else null
    val accessibilityActions = listOfNotNull(
        accessibilityAction(moveUpLabel, onMoveUp),
        accessibilityAction(moveDownLabel, moveDown),
        accessibilityAction(editLabel, onEdit),
        accessibilityAction(deleteLabel, onDelete),
    )

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            customActions = accessibilityActions
        },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textDecoration = if (isBought) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (quantity != null) {
            Text(
                text = quantity,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun accessibilityAction(
    label: String?,
    onClick: (() -> Unit)?,
): CustomAccessibilityAction? {
    if (label == null || onClick == null) return null
    return CustomAccessibilityAction(label) {
        onClick()
        true
    }
}

@Composable
private fun ProductDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(Dimens.iconButtonSize)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(DesignSystemR.drawable.ic_drag_handle_24),
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
