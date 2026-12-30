package ru.practicum.android.shoppinglist.feature.lists.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.core.designsystem.component.ConfirmDialog
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsDialog
import ru.practicum.android.shoppinglist.feature.lists.presentation.ListsIntent
import ru.practicum.android.shoppinglist.feature.lists.ui.components.ChangeIconSheet
import ru.practicum.android.shoppinglist.feature.lists.ui.components.CreateListDialog
import ru.practicum.android.shoppinglist.feature.lists.ui.components.RenameListDialog

/**
 * Показывает открытый диалог экрана списков.
 *
 * @param snackbarHostState снекбары диалогов, которые при ошибке остаются открытыми.
 */
@Composable
internal fun ListsDialogHost(
    dialog: ListsDialog?,
    onIntent: (ListsIntent) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    when (dialog) {
        ListsDialog.Create -> CreateListDialog(
            onConfirm = { onIntent(ListsIntent.ConfirmCreate(it)) },
            onDismiss = { onIntent(ListsIntent.DismissDialog) },
            snackbarHostState = snackbarHostState,
        )
        is ListsDialog.Rename -> RenameListDialog(
            currentTitle = dialog.title,
            onConfirm = { onIntent(ListsIntent.ConfirmRename(it)) },
            onDismiss = { onIntent(ListsIntent.DismissDialog) },
            snackbarHostState = snackbarHostState,
        )
        is ListsDialog.IconSheet -> ChangeIconSheet(
            currentIcon = dialog.icon,
            onSelect = { onIntent(ListsIntent.SelectIcon(it)) },
            onDismiss = { onIntent(ListsIntent.DismissDialog) },
        )
        is ListsDialog.Delete -> ConfirmDialog(
            title = stringResource(R.string.lists_delete_list_confirm, dialog.title),
            onConfirm = { onIntent(ListsIntent.ConfirmDelete) },
            onDismiss = { onIntent(ListsIntent.DismissDialog) },
        )
        ListsDialog.DeleteAll -> ConfirmDialog(
            title = stringResource(R.string.lists_delete_all),
            onConfirm = { onIntent(ListsIntent.ConfirmDeleteAll) },
            onDismiss = { onIntent(ListsIntent.DismissDialog) },
        )
        ListsDialog.Logout -> ConfirmDialog(
            title = stringResource(R.string.lists_logout_confirm),
            onConfirm = { onIntent(ListsIntent.ConfirmLogout) },
            onDismiss = { onIntent(ListsIntent.DismissDialog) },
            confirmText = stringResource(R.string.lists_logout),
        )
        null -> Unit
    }
}
