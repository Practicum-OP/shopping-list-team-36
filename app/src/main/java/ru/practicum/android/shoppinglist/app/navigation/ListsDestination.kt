package ru.practicum.android.shoppinglist.app.navigation

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import ru.practicum.android.shoppinglist.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.lists.navigation.ListsPane
import ru.practicum.android.shoppinglist.feature.products.navigation.ProductsPane

/** Ширина левой панели со списками на планшете. */
private val listsPaneWidth = 360.dp

/**
 * Стартовый экран со списками.
 *
 * На телефоне это обычный экран списков, тап открывает экран товаров через навигацию.
 * На планшете (окно от 600 dp в ширину и от 480 dp в высоту) списки слева, товары
 * выбранного списка справа. Условие по высоте нужно, чтобы телефон в горизонтальной
 * ориентации, где ширина тоже больше 600 dp, оставался с привычной вёрсткой.
 *
 * Пока списков нет, экран не делится: списки с пустым состоянием на всю ширину, как на телефоне,
 * потому что выбирать для правой панели нечего.
 *
 * Выбранный список хранится здесь и переживает поворот экрана.
 *
 * @param onOpenList открыть экран товаров на телефоне.
 */
@Composable
internal fun ListsDestination(onOpenList: (listId: Long) -> Unit) {
    var selectedListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var hasLists by rememberSaveable { mutableStateOf(true) }

    if (isTwoPaneLayout() && hasLists) {
        ListsDetailLayout(
            selectedListId = selectedListId,
            onSelectList = { selectedListId = it },
            onClearSelection = { selectedListId = null },
            onHasListsChange = { hasLists = it },
        )
    } else {
        ListsPane(
            selectedListId = null,
            onListClick = onOpenList,
            onSelectedListMissing = { selectedListId = null },
            onHasListsChange = { hasLists = it },
        )
    }
}

@Composable
private fun isTwoPaneLayout(): Boolean {
    val sizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) &&
        sizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
}

/**
 * Двухпанельная вёрстка: списки фиксированной ширины слева, товары справа.
 * Каждая панель забирает отступы от системных панелей только со своей стороны экрана.
 */
@Composable
private fun ListsDetailLayout(
    selectedListId: Long?,
    onSelectList: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onHasListsChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        ListsPane(
            selectedListId = selectedListId,
            onListClick = onSelectList,
            onSelectedListMissing = onClearSelection,
            onHasListsChange = onHasListsChange,
            modifier = Modifier
                .width(listsPaneWidth)
                .fillMaxHeight()
                .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End)),
        )
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
        ) {
            if (selectedListId == null) {
                NoListSelected()
            } else {
                key(selectedListId) { ProductsPane(listId = selectedListId) }
            }
        }
    }
}

/** Правая панель, пока список не выбран. */
@Composable
private fun NoListSelected() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.select_list),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 440, heightDp = 400)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 440,
    heightDp = 400,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NoListSelectedPreview() {
    ShoppingListTheme {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
            NoListSelected()
        }
    }
}
