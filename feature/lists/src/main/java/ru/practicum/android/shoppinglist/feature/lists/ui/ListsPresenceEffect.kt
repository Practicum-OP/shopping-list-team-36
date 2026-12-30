package ru.practicum.android.shoppinglist.feature.lists.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsUiState

/**
 * Для планшета: есть ли списки вообще и не удалили ли выбранный.
 * В поиске видна только часть списков, поэтому смотрим только на полный список.
 */
@Composable
internal fun ListsPresenceEffect(
    uiState: ListsUiState,
    selectedListId: Long?,
    onSelectedListMissing: () -> Unit,
    onHasListsChange: (Boolean) -> Unit,
) {
    val currentOnSelectedListMissing by rememberUpdatedState(onSelectedListMissing)
    val currentOnHasListsChange by rememberUpdatedState(onHasListsChange)
    LaunchedEffect(uiState, selectedListId) {
        val lists = when (uiState) {
            is ListsUiState.Content -> uiState.lists
            ListsUiState.Empty -> emptyList()
            else -> return@LaunchedEffect
        }
        currentOnHasListsChange(lists.isNotEmpty())
        if (selectedListId != null && lists.none { it.id == selectedListId }) currentOnSelectedListMissing()
    }
}
