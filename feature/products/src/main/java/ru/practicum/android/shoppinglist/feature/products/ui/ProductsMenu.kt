package ru.practicum.android.shoppinglist.feature.products.ui

import android.graphics.Rect
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.isDarkTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListColors
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProductsMenuSheet(
    listState: ProductsListState,
    horizontalSafe: WindowInsets,
    onDismiss: () -> Unit,
    onSortModeSelect: (SortMode) -> Unit,
    onDeleteAllClick: () -> Unit,
    onDeleteBoughtClick: () -> Unit,
) {
    val currentSortMode = when (listState) {
        is ProductsListState.Content -> listState.sortMode
        is ProductsListState.Empty -> listState.sortMode
        else -> null
    }
    val content = listState as? ProductsListState.Content
    val hasProducts = content?.items?.isNotEmpty() == true
    val hasBoughtProducts = content?.items?.any { it.isBought } == true
    ModalBottomSheet(
        modifier = Modifier
            .windowInsetsPadding(horizontalSafe)
            .padding(horizontal = Dimens.sheetMarginHorizontal),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = Dp.Unspecified,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ProductsMenuContent(
            currentSortMode = currentSortMode,
            onSortModeSelect = onSortModeSelect,
            onDeleteAllClick = onDeleteAllClick.takeIf { hasProducts },
            onDeleteBoughtClick = onDeleteBoughtClick.takeIf { hasBoughtProducts },
        )
    }
}

@Composable
private fun ProductsMenuContent(
    currentSortMode: SortMode?,
    onSortModeSelect: (SortMode) -> Unit,
    onDeleteAllClick: (() -> Unit)?,
    onDeleteBoughtClick: (() -> Unit)?,
) {
    Column {
        SortModeMenu(
            currentSortMode = currentSortMode,
            onSortModeSelect = onSortModeSelect,
        )

        if (onDeleteAllClick != null) {
            MenuTrailingIcon(
                iconPainter = painterResource(DesignSystemR.drawable.ic_trash_24),
                title = stringResource(R.string.products_delete_all),
                onClick = onDeleteAllClick,
            )
        }
        if (onDeleteBoughtClick != null) {
            MenuTrailingIcon(
                iconPainter = painterResource(DesignSystemR.drawable.ic_clear_24),
                title = stringResource(R.string.products_clean_purchased),
                onClick = onDeleteBoughtClick,
            )
        }
    }
}

@Composable
private fun MenuTrailingIcon(
    iconPainter: Painter,
    title: String,
    isHighlighted: Boolean = false,
    currentState: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val isRowClickable = trailing == null && onClick != null

    val rowModifier = when {
        isRowClickable -> Modifier.clickable(
            role = Role.Button,
            onClick = { onClick?.invoke() },
        )
        else -> Modifier.semantics(mergeDescendants = true) {}
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(rowModifier)
            .background(
                if (isHighlighted) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                },
            )
            .padding(horizontal = Dimens.spacing16)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MenuItemIcon(
            iconPainter = iconPainter,
            tint = if (isHighlighted && MaterialTheme.isDarkTheme) {
                MaterialTheme.colorScheme.inverseOnSurface
            } else {
                LocalContentColor.current
            },
        )
        MenuItemTexts(
            title = title,
            currentState = currentState,
            modifier = Modifier
                .padding(start = Dimens.spacing12)
                .weight(1f)
                .fillMaxHeight(),
            isHighlighted = isHighlighted,
        )
        if (trailing != null) {
            Box { trailing() }
        }
    }
}

@Composable
private fun MenuItemIcon(
    iconPainter: Painter,
    tint: Color,
) {
    Icon(
        modifier = Modifier.padding(vertical = Dimens.spacing16),
        painter = iconPainter,
        contentDescription = null,
        tint = tint,
    )
}

@Composable
private fun MenuItemTexts(
    title: String,
    currentState: String?,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        if (currentState != null) {
            Text(
                text = currentState,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isHighlighted) {
                    MaterialTheme.shoppingListColors.settingCurrentValueHighlighted
                } else {
                    MaterialTheme.shoppingListColors.settingCurrentValue
                },
            )
        }
    }
}

@Composable
private fun SortModeMenu(
    currentSortMode: SortMode?,
    onSortModeSelect: (SortMode) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val positionProvider = remember(view) {
        SortModePopupPositionProvider {
            val frame = Rect()
            view.getWindowVisibleDisplayFrame(frame)
            IntRect(left = frame.left, top = frame.top, right = frame.right, bottom = frame.bottom)
        }
    }

    Box {
        MenuTrailingIcon(
            iconPainter = painterResource(DesignSystemR.drawable.ic_swap_vert_24),
            title = stringResource(R.string.products_sort),
            isHighlighted = expanded,
            currentState = currentSortMode?.let { stringResource(it.labelRes) },
            trailing = {
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        painter = painterResource(DesignSystemR.drawable.ic_select_sort_24),
                        contentDescription = stringResource(R.string.products_cd_select_sorting_method),
                    )
                }
            },
        )

        if (expanded) {
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                SortModePopup(
                    currentSortMode = currentSortMode,
                    onModeClick = { mode ->
                        expanded = false
                        onSortModeSelect(mode)
                    },
                )
            }
        }
    }
}

@Composable
private fun SortModePopup(
    currentSortMode: SortMode?,
    onModeClick: (SortMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(Dimens.sortMenuCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = Dimens.sortMenuShadowElevation,
    ) {
        Column(
            modifier = Modifier
                .width(Dimens.sortMenuWidth)
                .padding(vertical = Dimens.spacing8),
        ) {
            SortMode.entries.forEach { mode ->
                SortModeItem(
                    mode = mode,
                    selected = mode == currentSortMode,
                    onClick = { onModeClick(mode) },
                )
            }
        }
    }
}

@Composable
private fun SortModeItem(
    mode: SortMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = stringResource(mode.labelRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = Dimens.sortMenuItemHeight)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        leadingIcon = {
            Icon(
                painter = painterResource(mode.iconRes),
                contentDescription = null,
            )
        },
        trailingIcon = {
            RadioButton(selected = selected, onClick = null)
        },
    )
}

internal class SortModePopupPositionProvider(
    private val visibleFramePx: () -> IntRect,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        // Справа: правый край плашки = правый край строки.
        // В RTL зеркалим: левый край плашки = левый край строки.
        val x = if (layoutDirection == LayoutDirection.Ltr) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }

        // windowSize у Popup внутри ModalBottomSheet не совпадает с видимой
        // областью, поэтому границы берём у корневого View.
        val measuredFrame = visibleFramePx()
        val visibleFrame = if (measuredFrame.width > 0 && measuredFrame.height > 0) {
            measuredFrame
        } else {
            IntRect(
                left = 0,
                top = 0,
                right = windowSize.width,
                bottom = windowSize.height,
            )
        }
        val maxX = (visibleFrame.right - popupContentSize.width)
            .coerceAtLeast(visibleFrame.left)

        // Верх плашки = верх строки, но если снизу не хватает места,
        // поднимаем её, чтобы не уйти за видимую область экрана.
        val maxY = (visibleFrame.bottom - popupContentSize.height)
            .coerceAtLeast(visibleFrame.top)

        return IntOffset(
            x = x.coerceIn(visibleFrame.left, maxX),
            y = anchorBounds.top.coerceIn(visibleFrame.top, maxY),
        )
    }
}

private val SortMode.labelRes: Int
    @StringRes get() = when (this) {
        SortMode.ALPHABET -> R.string.products_sort_by_alphabet
        SortMode.MANUAL -> R.string.products_sort_custom
    }

private val SortMode.iconRes: Int
    @DrawableRes get() = when (this) {
        SortMode.ALPHABET -> DesignSystemR.drawable.ic_sort_by_alpha_24
        SortMode.MANUAL -> DesignSystemR.drawable.ic_drag_pan_24
    }
