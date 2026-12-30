package ru.practicum.android.shoppinglist.feature.lists.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.practicum.android.shoppinglist.feature.lists.ui.ListsScreen

/**
 * Экран списков как левая панель планшетной вёрстки.
 *
 * @param selectedListId список, открытый в правой панели; его карточка подсвечена.
 * @param onListClick выбор списка.
 * @param onLogout выход из аккаунта подтверждён.
 * @param onSelectedListMissing выбранный список удалили, правую панель нужно очистить.
 * @param onHasListsChange появились первые списки или удалили последний.
 * @param modifier внешний модификатор.
 */
@Composable
fun ListsPane(
    selectedListId: Long?,
    onListClick: (listId: Long) -> Unit,
    onLogout: () -> Unit,
    onSelectedListMissing: () -> Unit,
    modifier: Modifier = Modifier,
    onHasListsChange: (Boolean) -> Unit = {},
) {
    ListsScreen(
        onListClick = onListClick,
        onLogout = onLogout,
        modifier = modifier,
        selectedListId = selectedListId,
        onSelectedListMissing = onSelectedListMissing,
        onHasListsChange = onHasListsChange,
    )
}
