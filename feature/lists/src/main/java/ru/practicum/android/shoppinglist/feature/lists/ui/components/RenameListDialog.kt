package ru.practicum.android.shoppinglist.feature.lists.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

/**
 * Диалог переименования списка по макету: строка «Переименование списка» без иконки,
 * поле с текущим названием, «Отмена» / «Переименовать».
 *
 * @param currentTitle текущее название списка, им предзаполняется поле.
 */
@Composable
internal fun RenameListDialog(
    currentTitle: String,
    onConfirm: (title: String) -> Unit,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    ListTitleDialog(
        headline = stringResource(R.string.lists_rename_list),
        iconRes = null,
        confirmText = stringResource(DesignSystemR.string.rename),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        initialTitle = currentTitle,
        snackbarHostState = snackbarHostState,
    )
}

@Preview(name = "Light", showBackground = true, widthDp = 412, heightDp = 500)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 500,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RenameListDialogPreview() {
    ShoppingListTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            RenameListDialog(currentTitle = "Продукты", onConfirm = {}, onDismiss = {})
        }
    }
}
