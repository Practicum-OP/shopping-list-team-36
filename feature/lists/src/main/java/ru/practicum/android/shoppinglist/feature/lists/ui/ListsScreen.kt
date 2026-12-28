package ru.practicum.android.shoppinglist.feature.lists.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.designsystem.component.AppSnackbarHost
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.component.AppFab
import ru.practicum.android.shoppinglist.core.designsystem.component.snackbarAtFabLevel
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.isDarkTheme
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsDialog
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsEvent
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsIntent
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsUiState
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsViewModel
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListsSearchOverlay
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListsSearchTopBar
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListsTopBar
import ru.practicum.android.shoppinglist.feature.lists.ui.components.isSearchPanelOpen
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

@Composable
internal fun ListsScreen(
    onListClick: (listId: Long) -> Unit,
    modifier: Modifier = Modifier,
    selectedListId: Long? = null,
    onSelectedListMissing: () -> Unit = {},
    onHasListsChange: (Boolean) -> Unit = {},
    viewModel: ListsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val currentOnListClick by rememberUpdatedState(onListClick)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val snackbarHostState = remember { SnackbarHostState() }
    val dialogSnackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(DesignSystemR.string.error_operation)

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    is ListsEvent.OpenList -> currentOnListClick(event.listId)
                    // Снекбар показываем в отдельной корутине, чтобы не задерживать следующие события;
                    // повторная ошибка заменяет текущий снекбар, а не встаёт в очередь.
                    // Диалог с полем при ошибке остаётся открытым и закрыл бы снекбар экрана
                    ListsEvent.ShowError -> launch {
                        val hostState = if (viewModel.dialog.value.isTitleDialog) {
                            dialogSnackbarHostState
                        } else {
                            snackbarHostState
                        }
                        hostState.currentSnackbarData?.dismiss()
                        hostState.showSnackbar(errorMessage)
                    }
                }
            }
        }
    }

    // Для планшета: есть ли списки вообще и не удалили ли выбранный.
    // В поиске видна только часть списков, поэтому смотрим только на полный список.
    val currentOnSelectedListMissing by rememberUpdatedState(onSelectedListMissing)
    val currentOnHasListsChange by rememberUpdatedState(onHasListsChange)
    LaunchedEffect(uiState, selectedListId) {
        val lists = when (val state = uiState) {
            is ListsUiState.Content -> state.lists
            ListsUiState.Empty -> emptyList()
            else -> return@LaunchedEffect
        }
        currentOnHasListsChange(lists.isNotEmpty())
        if (selectedListId != null && lists.none { it.id == selectedListId }) currentOnSelectedListMissing()
    }

    ListsContent(
        uiState = uiState,
        dialog = dialog,
        onIntent = viewModel::onIntent,
        modifier = modifier,
        searchQuery = searchQuery,
        snackbarHostState = snackbarHostState,
        dialogSnackbarHostState = dialogSnackbarHostState,
        selectedListId = selectedListId,
    )
}

/** Диалог с полем названия: закрывается, только когда действие удалось. */
private val ListsDialog?.isTitleDialog: Boolean
    get() = this is ListsDialog.Create || this is ListsDialog.Rename

@Composable
private fun ListsContent(
    uiState: ListsUiState,
    dialog: ListsDialog?,
    onIntent: (ListsIntent) -> Unit,
    modifier: Modifier = Modifier,
    searchQuery: String? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    dialogSnackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    selectedListId: Long? = null,
) {
    BackHandler(enabled = searchQuery != null) { onIntent(ListsIntent.CloseSearch) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { ListsScreenTopBar(searchQuery = searchQuery, onIntent = onIntent) },
    ) { innerPadding ->
        // При ошибке загрузки создавать список некуда: вместо кнопки на экране «Повторить»
        val isFabVisible = uiState != ListsUiState.Error
        Box(modifier = Modifier.fillMaxSize()) {
            ListsStateContent(
                uiState = uiState,
                innerPadding = innerPadding,
                onIntent = onIntent,
                deletingListId = (dialog as? ListsDialog.Delete)?.listId,
                selectedListId = selectedListId,
                isSearchPanelOpen = searchQuery != null && isSearchPanelOpen(searchQuery, uiState),
            )

            ListsBottomControls(
                isFabVisible = isFabVisible,
                snackbarHostState = snackbarHostState,
                innerPadding = innerPadding,
                onAddClick = { onIntent(ListsIntent.CreateList) },
            )

            if (searchQuery != null) {
                ListsSearchOverlay(
                    query = searchQuery,
                    uiState = uiState,
                    onIntent = onIntent,
                    topPadding = innerPadding.calculateTopPadding(),
                )
            }
        }
    }

    ListsDialogHost(dialog = dialog, onIntent = onIntent, snackbarHostState = dialogSnackbarHostState)
}

/** Кнопка добавления и снекбар рядом с ней. */
@Composable
private fun BoxScope.ListsBottomControls(
    isFabVisible: Boolean,
    snackbarHostState: SnackbarHostState,
    innerPadding: PaddingValues,
    onAddClick: () -> Unit,
) {
    if (isFabVisible) {
        AppFab(
            icon = painterResource(DesignSystemR.drawable.ic_plus_24),
            contentDescription = stringResource(R.string.lists_cd_add_list),
            onClick = onAddClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(innerPadding)
                .padding(end = Dimens.fabMarginHorizontal, bottom = Dimens.fabMarginBottom),
        )
    }
    AppSnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(innerPadding)
            .snackbarAtFabLevel(isFabVisible),
    )
}

/** В режиме поиска вместо обычной верхней панели шапка поиска. */
@Composable
private fun ListsScreenTopBar(searchQuery: String?, onIntent: (ListsIntent) -> Unit) {
    if (searchQuery != null) {
        ListsSearchTopBar(query = searchQuery, onIntent = onIntent)
    } else {
        ListsTopBar(
            isDarkTheme = MaterialTheme.isDarkTheme,
            onSearchClick = { onIntent(ListsIntent.OpenSearch) },
            onDeleteAllClick = { onIntent(ListsIntent.DeleteAllLists) },
            onThemeClick = { onIntent(ListsIntent.ToggleTheme) },
        )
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
private fun ListsContentPreview() {
    ShoppingListTheme {
        ListsContent(
            uiState = ListsUiState.Content(
                lists = listOf(
                    previewList(id = 1L, title = "Продукты", icon = ListIcon.SHOPPING_CART),
                    previewList(id = 2L, title = "Дом", icon = ListIcon.HOME),
                    previewList(id = 3L, title = "Подарки", icon = ListIcon.REDEEM),
                ),
            ),
            dialog = null,
            onIntent = {},
        )
    }
}

@Preview(name = "Empty search Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Empty search Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ListsEmptySearchPreview() {
    ShoppingListTheme {
        ListsContent(
            uiState = ListsUiState.EmptySearch(query = "Пар"),
            dialog = null,
            onIntent = {},
            searchQuery = "Пар",
        )
    }
}

@Preview(name = "Search error Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Search error Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ListsSearchErrorPreview() {
    ShoppingListTheme {
        ListsContent(uiState = ListsUiState.Error, dialog = null, onIntent = {}, searchQuery = "Пар")
    }
}

@Preview(name = "Empty Light", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(
    name = "Empty Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Empty Light 320x568", showBackground = true, widthDp = 320, heightDp = 568)
@Composable
private fun ListsEmptyPreview() {
    ShoppingListTheme {
        ListsContent(uiState = ListsUiState.Empty, dialog = null, onIntent = {})
    }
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
private fun ListsErrorPreview() {
    ShoppingListTheme {
        ListsContent(uiState = ListsUiState.Error, dialog = null, onIntent = {})
    }
}

private fun previewList(id: Long, title: String, icon: ListIcon) =
    ShoppingList(id = id, title = title, icon = icon, sortMode = SortMode.MANUAL)
