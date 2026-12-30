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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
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
 * На телефоне это обычный экран списков. На планшете списки слева, товары выбранного списка справа.
 * Раскладку и выбранный список определяет [AppNavHost].
 *
 * Пока списков нет, экран не делится: списки с пустым состоянием на всю ширину, как на телефоне,
 * потому что выбирать для правой панели нечего.
 *
 * @param isTwoPane показывать списки и товары рядом.
 * @param selectedListId список, открытый в правой панели.
 * @param onListClick тап по списку.
 * @param onLogout выход из аккаунта подтверждён.
 * @param onSelectedListMissing выбранный список удалили.
 */
@Composable
internal fun ListsDestination(
    isTwoPane: Boolean,
    selectedListId: Long?,
    onListClick: (listId: Long) -> Unit,
    onLogout: () -> Unit,
    onSelectedListMissing: () -> Unit,
    paneStores: PaneViewModelStores = viewModel { PaneViewModelStores() },
) {
    var hasLists by rememberSaveable { mutableStateOf(true) }

    // После смены списка прежняя панель уже ушла из композиции, её ViewModel больше не нужна
    LaunchedEffect(paneStores, selectedListId) { paneStores.retainOnly(selectedListId) }

    if (isTwoPane && hasLists) {
        ListsDetailLayout(
            selectedListId = selectedListId,
            onListClick = onListClick,
            onLogout = onLogout,
            onSelectedListMissing = onSelectedListMissing,
            onHasListsChange = { hasLists = it },
            productsPane = { listId -> ScopedProductsPane(listId, paneStores) },
        )
    } else {
        ListsPane(
            selectedListId = null,
            onListClick = onListClick,
            onLogout = onLogout,
            onSelectedListMissing = onSelectedListMissing,
            onHasListsChange = { hasLists = it },
        )
    }
}

/**
 * Окно от 600 dp в ширину и от 480 dp в высоту. Условие по высоте нужно, чтобы телефон
 * в горизонтальной ориентации, где ширина тоже больше 600 dp, оставался с привычной вёрсткой.
 */
@Composable
internal fun isTwoPaneLayout(): Boolean {
    val sizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) &&
        sizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
}

/** Панель товаров, ViewModel которой живёт, пока выбран её список. */
@Composable
private fun ScopedProductsPane(listId: Long, paneStores: PaneViewModelStores) {
    val parent = checkNotNull(LocalViewModelStoreOwner.current)
    val owner = remember(listId, parent, paneStores) { paneStores.ownerFor(listId, parent) }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        ProductsPane(listId = listId)
    }
}

/**
 * Двухпанельная вёрстка: списки фиксированной ширины слева, товары справа.
 * Каждая панель забирает отступы от системных панелей только со своей стороны экрана.
 */
@Composable
private fun ListsDetailLayout(
    selectedListId: Long?,
    onListClick: (Long) -> Unit,
    onLogout: () -> Unit,
    onSelectedListMissing: () -> Unit,
    onHasListsChange: (Boolean) -> Unit,
    productsPane: @Composable (listId: Long) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        ListsPane(
            selectedListId = selectedListId,
            onListClick = onListClick,
            onLogout = onLogout,
            onSelectedListMissing = onSelectedListMissing,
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
                key(selectedListId) { productsPane(selectedListId) }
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
