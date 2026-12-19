package ru.practicum.android.shoppinglist.feature.lists.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.designsystem.component.IconCircle
import ru.practicum.android.shoppinglist.core.designsystem.icon.drawableRes
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.feature.lists.ui.contentDescriptionRes

private val sheetMaxWidth = 400.dp
private val iconGridWidth = 320.dp
private val iconGridSpacing = Dimens.spacing16
private val iconGridVerticalPadding = Dimens.spacing24

/**
 * Нижний лист выбора иконки списка.
 *
 * Тап по иконке сначала прячет лист с анимацией, затем вызывает [onSelect].
 * Тап вне листа, свайп вниз и системный «назад» вызывают [onDismiss].
 *
 * @param currentIcon текущая иконка списка: для TalkBack отмечена как выбранная.
 * @param onSelect выбрана иконка.
 * @param onDismiss лист закрыт без выбора.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChangeIconSheet(
    currentIcon: ListIcon,
    onSelect: (ListIcon) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // В альбомной ориентации лист выше экрана. Без этого он заходит под статус-бар,
        // и Material добавляет над ручкой отступ на его высоту
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { SheetDragHandle() },
        contentWindowInsets = { WindowInsets.navigationBars },
    ) {
        IconGrid(
            currentIcon = currentIcon,
            onIconClick = { icon ->
                scope.launch { sheetState.hide() }.invokeOnCompletion { onSelect(icon) }
            },
        )
    }
}

@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier
            .padding(vertical = Dimens.sheetDragHandleTopPadding)
            .size(width = Dimens.sheetDragHandleWidth, height = Dimens.sheetDragHandleHeight)
            .background(MaterialTheme.colorScheme.outline, CircleShape),
    )
}

/** Сетка иконок: по макету пять в ряд с отступом 16 dp. В альбомной ориентации прокручивается. */
@Composable
private fun IconGrid(
    currentIcon: ListIcon,
    onIconClick: (ListIcon) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        FlowRow(
            modifier = Modifier
                .width(iconGridWidth)
                .padding(vertical = iconGridVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(iconGridSpacing, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(iconGridSpacing),
        ) {
            ListIcon.entries.forEach { icon ->
                IconCircle(
                    iconRes = icon.drawableRes,
                    onClick = { onIconClick(icon) },
                    contentDescription = stringResource(icon.contentDescriptionRes),
                    modifier = Modifier.semantics { selected = icon == currentIcon },
                )
            }
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun IconGridPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            IconGrid(currentIcon = ListIcon.SHOPPING_CART, onIconClick = {})
        }
    }
}
