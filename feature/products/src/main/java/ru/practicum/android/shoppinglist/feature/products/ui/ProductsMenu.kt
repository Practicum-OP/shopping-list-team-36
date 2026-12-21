package ru.practicum.android.shoppinglist.feature.products.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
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
) {
    val currentSortMode = when (listState) {
        is ProductsListState.Content -> listState.sortMode
        is ProductsListState.Empty -> listState.sortMode
        else -> null
    }
    ModalBottomSheet(
        modifier = Modifier
            .windowInsetsPadding(horizontalSafe)
            .padding(horizontal = Dimens.sheetMarginHorizontal),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = Dp.Unspecified,
    ) {
        ProductsMenuContent(currentSortMode = currentSortMode)
    }
}

@Composable
private fun ProductsMenuContent(currentSortMode: SortMode?) {
    Column {
        MenuTrailingIcon(
            iconPainter = painterResource(DesignSystemR.drawable.ic_swap_vert_24),
            title = stringResource(R.string.products_sort),
            currentState = when (currentSortMode) {
                SortMode.ALPHABET -> stringResource(R.string.products_sort_by_alphabet)
                SortMode.MANUAL -> stringResource(R.string.products_sort_custom)
                null -> null
            },
            trailingIconButton = TrailingIconButton(
                painter = painterResource(DesignSystemR.drawable.ic_select_sort_24),
                contentDescription = stringResource(R.string.products_cd_select_sorting_method),
                // Реализация в другой задаче
                onClick = {}
            ),
        )

        MenuTrailingIcon(
            iconPainter = painterResource(DesignSystemR.drawable.ic_trash_24),
            title = stringResource(R.string.products_delete_all),
            // Реализация в другой задаче
            onClick = {},
        )
        MenuTrailingIcon(
            iconPainter = painterResource(DesignSystemR.drawable.ic_clear_24),
            title = stringResource(R.string.products_clean_purchased),
            // Реализация в другой задаче
            onClick = {},
        )
    }
}

private data class TrailingIconButton(
    val painter: Painter,
    val contentDescription: String,
    val onClick: () -> Unit,
)

@Composable
private fun MenuTrailingIcon(
    iconPainter: Painter,
    title: String,
    currentState: String? = null,
    trailingIconButton: TrailingIconButton? = null,
    onClick: (() -> Unit)? = null,
) {
    val isRowClickable = trailingIconButton == null && onClick != null

    val rowModifier = when {
        isRowClickable -> Modifier.clickable(
            role = Role.Button,
            onClick = { onClick?.invoke() }
        )
        else -> Modifier.semantics(mergeDescendants = true) {}
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(rowModifier)
            .padding(horizontal = Dimens.spacing16)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MenuItemIcon(iconPainter = iconPainter)
        MenuItemTexts(
            title = title,
            currentState = currentState,
            modifier = Modifier
                .padding(start = Dimens.spacing12)
                .weight(1f)
                .fillMaxHeight(),
        )
        if (trailingIconButton != null) {
            IconButton(onClick = trailingIconButton.onClick) {
                Icon(
                    painter = trailingIconButton.painter,
                    contentDescription = trailingIconButton.contentDescription
                )
            }
        }
    }
}

@Composable
private fun MenuItemIcon(iconPainter: Painter) {
    Icon(
        modifier = Modifier.padding(vertical = Dimens.spacing16),
        painter = iconPainter,
        contentDescription = null
    )
}

@Composable
private fun MenuItemTexts(
    title: String,
    currentState: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (currentState != null) {
            Text(
                text = currentState,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.shoppingListColors.settingCurrentValue,
            )
        }
    }
}
