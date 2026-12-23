package ru.practicum.android.shoppinglist.feature.lists.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import ru.practicum.android.shoppinglist.core.designsystem.component.SwipeActionButton
import ru.practicum.android.shoppinglist.core.designsystem.component.SwipeActionsBox
import ru.practicum.android.shoppinglist.core.model.ShoppingList
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsIntent
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

@Composable
private fun ListSwipeActions(
    renameLabel: String,
    copyLabel: String,
    deleteLabel: String,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    SwipeActionButton(DesignSystemR.drawable.ic_content_edit_24, renameLabel, onClick = onRename)
    SwipeActionButton(DesignSystemR.drawable.ic_content_copy_24, copyLabel, onClick = onCopy)
    SwipeActionButton(DesignSystemR.drawable.ic_trash_24, deleteLabel, onClick = onDelete)
}

/**
 * Карточка списка со свайпом: переименовать, копировать, удалить.
 * Пока открыт любой свайп, тап по карточке только закрывает его.
 * Пока открыт диалог удаления этого списка ([isPendingDelete]), карточка остаётся смахнутой до конца.
 * [isSelected] подсвечивает список, открытый в правой панели на планшете.
 */
@Composable
internal fun SwipeableListCard(
    list: ShoppingList,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onIntent: (ListsIntent) -> Unit,
    isAnyOpen: Boolean,
    onCloseSwipe: () -> Unit,
    isPendingDelete: Boolean = false,
    isSelected: Boolean = false,
) {
    val renameLabel = stringResource(R.string.lists_cd_rename_list)
    val copyLabel = stringResource(R.string.lists_cd_copy_list)
    val deleteLabel = stringResource(R.string.lists_cd_delete_list)

    SwipeActionsBox(
        isOpen = isOpen,
        onOpenChange = onOpenChange,
        onFullSwipe = { onIntent(ListsIntent.DeleteList(list)) },
        isFullSwipeHeld = isPendingDelete,
        actions = {
            ListSwipeActions(
                renameLabel = renameLabel,
                copyLabel = copyLabel,
                deleteLabel = deleteLabel,
                onRename = { onIntent(ListsIntent.RenameList(list)) },
                onCopy = { onIntent(ListsIntent.CopyList(list)) },
                onDelete = { onIntent(ListsIntent.DeleteList(list)) },
            )
        },
        fullSwipeAction = {
            SwipeActionButton(
                iconRes = DesignSystemR.drawable.ic_trash_24,
                contentDescription = deleteLabel,
                onClick = { onIntent(ListsIntent.DeleteList(list)) },
                isFilled = true,
            )
        },
    ) {
        ListCard(
            title = list.title,
            icon = list.icon,
            selected = isSelected,
            onClick = {
                if (isAnyOpen) onCloseSwipe() else onIntent(ListsIntent.OpenList(list.id))
            },
            onIconClick = {
                if (isAnyOpen) onCloseSwipe() else onIntent(ListsIntent.ChangeIcon(list))
            },
            modifier = Modifier.semantics {
                customActions = listOf(
                    CustomAccessibilityAction(renameLabel) { onIntent(ListsIntent.RenameList(list)); true },
                    CustomAccessibilityAction(copyLabel) { onIntent(ListsIntent.CopyList(list)); true },
                    CustomAccessibilityAction(deleteLabel) { onIntent(ListsIntent.DeleteList(list)); true },
                )
            },
        )
    }
}
