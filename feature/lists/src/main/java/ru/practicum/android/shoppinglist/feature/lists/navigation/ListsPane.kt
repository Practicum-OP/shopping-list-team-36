package ru.practicum.android.shoppinglist.feature.lists.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.practicum.android.shoppinglist.feature.lists.ui.ListsScreen

/**
 * Экран списков как левая панель планшетной вёрстки.
 *
 * @param selectedListId список, открытый в правой панели; его карточка подсвечена.
 * @param onListClick выбор списка.
 * @param onSelectedListMissing выбранный список удалили, правую панель нужно очистить.
 * @param modifier внешний модификатор.
 */
@Composable
fun ListsPane(
    selectedListId: Long?,
    onListClick: (listId: Long) -> Unit,
    onSelectedListMissing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListsScreen(
        onListClick = onListClick,
        modifier = modifier,
        selectedListId = selectedListId,
        onSelectedListMissing = onSelectedListMissing,
    )
}
