package ru.practicum.android.shoppinglist.feature.lists.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.core.designsystem.component.ErrorMessage
import ru.practicum.android.shoppinglist.core.designsystem.component.LoadingIndicator
import ru.practicum.android.shoppinglist.core.designsystem.component.screenCentered
import ru.practicum.android.shoppinglist.core.designsystem.component.PlaceholderMessage
import ru.practicum.android.shoppinglist.core.designsystem.component.fabListReservedHeight
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsIntent
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsUiState
import ru.practicum.android.shoppinglist.feature.lists.ui.components.SwipeableListCard

/**
 * Основная область экрана списков по состоянию: заглушки, загрузка, ошибка или карточки.
 *
 * @param isSearchPanelOpen контент закрыт панелью поиска. Загрузку и ошибку тогда показывает она,
 * иначе TalkBack нашёл бы под панелью вторую кнопку «Повторить».
 */
@Composable
internal fun ListsStateContent(
    uiState: ListsUiState,
    innerPadding: PaddingValues,
    onIntent: (ListsIntent) -> Unit,
    deletingListId: Long?,
    selectedListId: Long? = null,
    isSearchPanelOpen: Boolean = false,
) {
    when (uiState) {
        ListsUiState.Empty -> PlaceholderMessage(
            imageRes = MaterialTheme.shoppingListImages.emptyLists,
            title = stringResource(R.string.lists_empty),
            description = stringResource(R.string.lists_empty_description),
            modifier = Modifier.screenCentered(innerPadding),
        )
        is ListsUiState.Content, is ListsUiState.Search -> ListsColumn(
            uiState = uiState,
            innerPadding = innerPadding,
            onIntent = onIntent,
            deletingListId = deletingListId,
            selectedListId = selectedListId,
        )
        // «Ничего не найдено» показывает панель поиска поверх контента
        is ListsUiState.EmptySearch -> Unit
        ListsUiState.Loading -> if (!isSearchPanelOpen) {
            LoadingIndicator(modifier = Modifier.screenCentered(innerPadding))
        }
        ListsUiState.Error -> if (!isSearchPanelOpen) {
            ErrorMessage(
                title = stringResource(R.string.lists_error_title),
                onRetry = { onIntent(ListsIntent.Retry) },
                modifier = Modifier.screenCentered(innerPadding),
            )
        }
    }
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
