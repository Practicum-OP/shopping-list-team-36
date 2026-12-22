package ru.practicum.android.shoppinglist.feature.products.ui

import android.content.res.Configuration
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.compose.viewmodel.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.component.PlaceholderMessage
import ru.practicum.android.shoppinglist.core.designsystem.component.fabListReservedHeight
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductCardUi
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsEvent
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsIntent
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsUiState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsViewModel
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductCard
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductEditorFabHost
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductFormEditor
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductFormSheet

@Composable
internal fun ProductsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    // Показ ошибки добавится вместе с макетом состояния ошибки
                    ProductsEvent.ShowError -> Unit
                }
            }
        }
    }

    ProductsContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
internal fun ProductsContent(
    uiState: ProductsUiState,
    onIntent: (ProductsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {

    Scaffold(
        modifier = modifier
            .fillMaxSize(),
        topBar = {
            ProductsTopBar(
                listTitle = uiState.listTitle,
                onBackClick = onBack,
                onMenuClick = { onIntent(ProductsIntent.Overlay.MenuClick) }
            )
        },
    ) { innerPadding ->
        ProductsStateContent(
            productsListState = uiState.listState,
            innerPadding = innerPadding,
            onIntent = onIntent,
        )
    }
    // Для отступов в горизонтальной ориентации, чтобы карточки не заходили под вырез камеры
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    if (uiState.isMenuOpen) {
        ProductsMenuSheet(
            listState = uiState.listState,
            horizontalSafe = horizontalSafe,
            onDismiss = { onIntent(ProductsIntent.Overlay.DismissMenu) },
        )
    }

    if (uiState.listState is ProductsListState.Content ||
        uiState.listState is ProductsListState.Empty
    ) {
        ProductsFabHost(
            horizontalSafe = horizontalSafe,
            uiState = uiState,
            onIntent = onIntent
        )
    }
}

@Composable
private fun ProductsStateContent(
    productsListState: ProductsListState,
    innerPadding: PaddingValues,
    onIntent: (ProductsIntent) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (productsListState) {
            is ProductsListState.Empty -> EmptyProducts(innerPadding = innerPadding)
            is ProductsListState.Content -> ProductsColumn(
                content = productsListState,
                innerPadding = innerPadding,
                onIntent = onIntent,
            )
            // Загрузка из локальной БД мгновенная, отдельного кадра в макете нет
            ProductsListState.Loading -> Unit
            // Макета ошибок нет, сделаем отдельно
            ProductsListState.Error -> Unit
        }
    }
}

@Composable
private fun ProductsFabHost(
    horizontalSafe: WindowInsets,
    uiState: ProductsUiState,
    onIntent: (ProductsIntent) -> Unit,
) {
    val draft = when (val form = uiState.form) {
        is ProductFormState.Add -> form.draft
        is ProductFormState.Edit -> form.draft
        ProductFormState.Closed -> null
    }
    ProductEditorFabHost(
        isEditorOpen = draft != null,
        onFabClick = {
            Log.d("MyLog", "onFabClick ${uiState.form}")
            when (uiState.form){
                is ProductFormState.Add -> {
                    onIntent(ProductsIntent.Form.Save)
                }
                is ProductFormState.Edit -> {

                }
                ProductFormState.Closed -> {
                    onIntent(ProductsIntent.Form.AddClick)
                }
            }
        },
        onDismiss = { onIntent(ProductsIntent.Form.DismissForm) },
        sheet = {
            when (uiState.form){
                is ProductFormState.Add -> {
                    ProductFormEditor(
                        draft = uiState.form.draft,
                        onDraftChange = { newDraft ->
                            onIntent(ProductsIntent.Form.ChangeDraft(newDraft))
                        }
                    )
                }
                is ProductFormState.Edit -> {

                }
                else -> {}
            }
//            if (draft != null) {
////                ProductFormSheet(
////                    draft = draft,
////                    onDraftChange = { newDraft ->
////                        onIntent(ProductsIntent.Form.ChangeDraft(newDraft))
////                    },
////                )
//                ProductFormEditor(
//                    draft = draft,
//                    onDraftChange = { newDraft ->
//                        onIntent(ProductsIntent.Form.ChangeDraft(newDraft))
//                    },
//                )
//            }
        },
    )
}

/**
 * По макету заглушка стоит по центру всего экрана, а не области под верхней панелью.
 * Снизу берём такой же отступ, как сверху: центр области совпадает с центром экрана,
 * и заглушка не заезжает под панель.
 */
@Composable
private fun EmptyProducts(innerPadding: PaddingValues) {
    val topPadding = innerPadding.calculateTopPadding()
    val layoutDirection = LocalLayoutDirection.current
    PlaceholderMessage(
        imageRes = MaterialTheme.shoppingListImages.emptyProducts,
        title = stringResource(R.string.products_empty),
        description = stringResource(R.string.products_empty_description),
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = topPadding,
                end = innerPadding.calculateEndPadding(layoutDirection),
                bottom = topPadding,
            ),
    )
}

@Composable
private fun ProductsColumn(
    content: ProductsListState.Content,
    innerPadding: PaddingValues,
    onIntent: (ProductsIntent) -> Unit,
) {
    val isSortMode = content.sortMode == SortMode.MANUAL
    val products = content.items
    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Боковые insets нужны в горизонтальной ориентации, чтобы карточки не заходили под вырез камеры
        contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            bottom = fabListReservedHeight(),
        ),
    ) {
        items(items = products, key = { it.id }) { product ->
            ProductCard(
                product = product,
                isSortMode = isSortMode,
                onBoughtChange = { onIntent(ProductsIntent.ListAction.ToggleBought(productId = product.id)) },
                isDragging = false,
                // Перетаскивания будут реализованы в другой задаче
            )
        }
    }
}

@Preview(name = "Content Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Content Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductsContentPreview() {
    ProductsScreenPreview(
        uiState = ProductsUiState(
            listTitle = "Продукты",
            listState = ProductsListState.Content(
                items = previewProducts,
                sortMode = SortMode.MANUAL,
            ),
        ),
    )
}
@Preview(name = "Empty Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Empty Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductsEmptyPreview() {
    ProductsScreenPreview(
        uiState = ProductsUiState(
            listTitle = "Продукты",
            listState = ProductsListState.Empty(sortMode = SortMode.MANUAL),
        ),
    )
}
@Preview(name = "Menu Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Menu Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductsMenuPreview() {
    ProductsScreenPreview(
        uiState = ProductsUiState(
            listTitle = "Продукты",
            listState = ProductsListState.Content(
                items = previewProducts,
                sortMode = SortMode.MANUAL,
            ),
            isMenuOpen = true,
        ),
    )
}
@Composable
private fun ProductsScreenPreview(uiState: ProductsUiState) {
    ShoppingListTheme {
        ProductsContent(
            uiState = uiState,
            onIntent = {},
            onBack = {},
        )
    }
}
private val previewProducts = listOf(
    ProductCardUi(id = 1L, name = "Яблоки", quantity = "1 кг", isBought = true),
    ProductCardUi(id = 2L, name = "Яйца", quantity = "10 шт", isBought = false),
    ProductCardUi(id = 3L, name = "Молоко", quantity = "1 л", isBought = false),
    ProductCardUi(id = 4L, name = "Сыр", quantity = "1 уп", isBought = false),
)
