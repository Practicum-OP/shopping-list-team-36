package ru.practicum.android.shoppinglist.feature.products.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.designsystem.component.AppSnackbarHost
import ru.practicum.android.shoppinglist.core.designsystem.component.ErrorMessage
import ru.practicum.android.shoppinglist.core.designsystem.component.LoadingIndicator
import ru.practicum.android.shoppinglist.core.designsystem.component.screenCentered
import ru.practicum.android.shoppinglist.core.designsystem.component.snackbarAtFabLevel
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.compose.viewmodel.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.component.PlaceholderMessage
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.DeleteDialogState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductCardUi
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductFormState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsEvent
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsIntent
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsListState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsUiState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsViewModel
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductEditorFabHost
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductFormEditor
import ru.practicum.android.shoppinglist.feature.products.ui.components.ProductsReorderableList

@Composable
internal fun ProductsScreen(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    viewModel: ProductsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(DesignSystemR.string.error_operation)

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    // Ошибку загрузки уже показывает заглушка, снекбар её бы дублировал.
                    // Состояние читаем из ViewModel: стор выставляет Error до отправки события,
                    // а до перерисовки экрана значение в композиции ещё старое.
                    // Повторная ошибка заменяет текущий снекбар, а не встаёт в очередь
                    ProductsEvent.ShowError -> if (viewModel.uiState.value.listState != ProductsListState.Error) {
                        launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(errorMessage)
                        }
                    }
                }
            }
        }
    }

    ProductsContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        onBack = onBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
internal fun ProductsContent(
    uiState: ProductsUiState,
    onIntent: (ProductsIntent) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val deletingProductId = (uiState.dialog as? DeleteDialogState.DeleteItem)?.productId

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
            deletingProductId = deletingProductId,
            snackbarHostState = snackbarHostState,
        )
    }
    // Для отступов в горизонтальной ориентации, чтобы карточки не заходили под вырез камеры
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    if (uiState.isMenuOpen) {
        ProductsMenuSheet(
            listState = uiState.listState,
            horizontalSafe = horizontalSafe,
            onDismiss = { onIntent(ProductsIntent.Overlay.DismissMenu) },
            onSortModeSelect = { mode ->
                onIntent(ProductsIntent.ListAction.SortModeChange(mode))
            },
            onDeleteAllClick = { onIntent(ProductsIntent.Overlay.DeleteAll) },
            onDeleteBoughtClick = { onIntent(ProductsIntent.Overlay.DeleteBought) },
        )
    }

    if (uiState.listState.isFabVisible) {
        ProductsFabHost(
            uiState = uiState,
            onIntent = onIntent,
            snackbarHostState = snackbarHostState,
        )
    }

    ProductsDialogHost(dialog = uiState.dialog, onIntent = onIntent)
}

@Composable
private fun ProductsStateContent(
    productsListState: ProductsListState,
    innerPadding: PaddingValues,
    onIntent: (ProductsIntent) -> Unit,
    deletingProductId: Long?,
    snackbarHostState: SnackbarHostState,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (productsListState) {
            is ProductsListState.Empty -> EmptyProducts(innerPadding = innerPadding)
            is ProductsListState.Content -> ProductsReorderableList(
                content = productsListState,
                innerPadding = innerPadding,
                onIntent = onIntent,
                deletingProductId = deletingProductId,
            )
            ProductsListState.Loading -> LoadingIndicator(modifier = Modifier.screenCentered(innerPadding))
            ProductsListState.Error -> ErrorMessage(
                title = stringResource(R.string.products_error_title),
                onRetry = { onIntent(ProductsIntent.Retry) },
                modifier = Modifier.screenCentered(innerPadding),
            )
        }
        // Когда видна кнопка, снекбар показывает её хост: он рисуется поверх затемнения и формы
        if (!productsListState.isFabVisible) {
            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(innerPadding)
                    .snackbarAtFabLevel(isFabVisible = false),
            )
        }
    }
}

@Composable
private fun ProductsFabHost(
    uiState: ProductsUiState,
    onIntent: (ProductsIntent) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val draft = when (val form = uiState.form) {
        is ProductFormState.Add -> form.draft
        is ProductFormState.Edit -> form.draft
        ProductFormState.Closed -> null
    }
    ProductEditorFabHost(
        isEditorOpen = draft != null,
        onFabClick = {
            when (uiState.form) {
                ProductFormState.Closed -> onIntent(ProductsIntent.Form.AddClick)
                is ProductFormState.Add, is ProductFormState.Edit ->
                    onIntent(ProductsIntent.Form.Save)
            }
        },
        onDismiss = { onIntent(ProductsIntent.Form.DismissForm) },
        snackbar = { AppSnackbarHost(hostState = snackbarHostState) },
        sheet = {
            if (draft != null) {
                ProductFormEditor(
                    draft = draft,
                    onDraftChange = { onIntent(ProductsIntent.Form.ChangeDraft(it)) },
                )
            }
        },
    )
}

private val ProductsListState.isFabVisible: Boolean
    get() = this is ProductsListState.Content || this is ProductsListState.Empty

@Composable
private fun EmptyProducts(innerPadding: PaddingValues) {
    PlaceholderMessage(
        imageRes = MaterialTheme.shoppingListImages.emptyProducts,
        title = stringResource(R.string.products_empty),
        description = stringResource(R.string.products_empty_description),
        modifier = Modifier.screenCentered(innerPadding),
    )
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

@Preview(name = "Error Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Error Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProductsErrorPreview() {
    ProductsScreenPreview(
        uiState = ProductsUiState(listTitle = "Продукты", listState = ProductsListState.Error),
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
