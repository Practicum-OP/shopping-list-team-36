package ru.practicum.android.shoppinglist.feature.lists.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import ru.practicum.android.shoppinglist.core.designsystem.component.SwipeActionButton
import ru.practicum.android.shoppinglist.core.designsystem.component.SwipeActionsBox
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.core.designsystem.component.AppFab
import ru.practicum.android.shoppinglist.core.designsystem.component.PlaceholderMessage
import ru.practicum.android.shoppinglist.core.designsystem.component.fabListReservedHeight
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.isDarkTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.core.model.SortMode
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsDialog
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsEvent
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsIntent
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsUiState
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsViewModel
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListCard
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListsSearchOverlay
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListsSearchTopBar
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ListsTopBar
import ru.practicum.android.shoppinglist.feature.lists.ui.components.SwipeableListCard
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

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    is ListsEvent.OpenList -> currentOnListClick(event.listId)
                    // Показ ошибки добавится вместе с макетом состояния ошибки
                    ListsEvent.ShowError -> Unit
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
        selectedListId = selectedListId,
    )
}

@Composable
private fun ListsContent(
    uiState: ListsUiState,
    dialog: ListsDialog?,
    onIntent: (ListsIntent) -> Unit,
    modifier: Modifier = Modifier,
    searchQuery: String? = null,
    selectedListId: Long? = null,
) {
    BackHandler(enabled = searchQuery != null) { onIntent(ListsIntent.CloseSearch) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { ListsScreenTopBar(searchQuery = searchQuery, onIntent = onIntent) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState) {
                ListsUiState.Empty -> EmptyLists(innerPadding = innerPadding)
                is ListsUiState.Content, is ListsUiState.Search -> ListsColumn(
                    uiState = uiState,
                    innerPadding = innerPadding,
                    onIntent = onIntent,
                    deletingListId = (dialog as? ListsDialog.Delete)?.listId,
                    selectedListId = selectedListId,
                )
                // «Ничего не найдено» показывает панель поиска поверх контента
                is ListsUiState.EmptySearch -> Unit
                // Загрузка из локальной БД мгновенная, отдельного кадра в макете нет
                ListsUiState.Loading -> Unit
                // Макета нет, сделаем отдельно
                ListsUiState.Error -> Unit
            }

            AppFab(
                icon = painterResource(DesignSystemR.drawable.ic_plus_24),
                contentDescription = stringResource(R.string.lists_cd_add_list),
                onClick = { onIntent(ListsIntent.CreateList) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(innerPadding)
                    .padding(end = Dimens.fabMarginHorizontal, bottom = Dimens.fabMarginBottom),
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

    ListsDialogHost(dialog = dialog, onIntent = onIntent)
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

/**
 * По макету заглушка стоит по центру всего экрана, а не области под верхней панелью.
 * Снизу берём такой же отступ, как сверху: центр области совпадает с центром экрана,
 * и заглушка не заезжает под панель.
 */
@Composable
private fun EmptyLists(innerPadding: PaddingValues) {
    val topPadding = innerPadding.calculateTopPadding()
    val layoutDirection = LocalLayoutDirection.current
    PlaceholderMessage(
        imageRes = MaterialTheme.shoppingListImages.emptyLists,
        title = stringResource(R.string.lists_empty),
        description = stringResource(R.string.lists_empty_description),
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

/** Список карточек: все списки или результаты поиска. */
@Composable
private fun ListsColumn(
    uiState: ListsUiState,
    innerPadding: PaddingValues,
    onIntent: (ListsIntent) -> Unit,
    deletingListId: Long? = null,
    selectedListId: Long? = null,
) {
    val lists = when (uiState) {
        is ListsUiState.Content -> uiState.lists
        is ListsUiState.Search -> uiState.results
        else -> emptyList()
    }
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()
    // Открыт только один свайп; скролл и тап мимо его закрывают
    var openedListId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) openedListId = null
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { openedListId = null } },
        // Боковые insets нужны в горизонтальной ориентации, чтобы карточки не заходили под вырез камеры
        contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection) + Dimens.screenHorizontalPadding,
            end = innerPadding.calculateEndPadding(layoutDirection) + Dimens.screenHorizontalPadding,
            top = innerPadding.calculateTopPadding() + Dimens.spacing16,
            bottom = fabListReservedHeight(),
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        items(items = lists, key = { it.id }) { list ->
            SwipeableListCard(
                list = list,
                isOpen = openedListId == list.id,
                onOpenChange = { isOpen ->
                    openedListId = if (isOpen) list.id else openedListId.takeUnless { it == list.id }
                },
                onIntent = { intent ->
                    openedListId = null
                    onIntent(intent)
                },
                isAnyOpen = openedListId != null,
                onCloseSwipe = { openedListId = null },
                isPendingDelete = list.id == deletingListId,
                isSelected = list.id == selectedListId,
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

private fun previewList(id: Long, title: String, icon: ListIcon) =
    ShoppingList(id = id, title = title, icon = icon, sortMode = SortMode.MANUAL)
