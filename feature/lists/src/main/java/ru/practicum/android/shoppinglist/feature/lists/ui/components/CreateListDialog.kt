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

/** Диалог создания списка: «Добавление списка», поле названия, «Отмена» / «Создать». */
@Composable
internal fun CreateListDialog(
    onConfirm: (title: String) -> Unit,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    ListTitleDialog(
        headline = stringResource(R.string.lists_add_list_title),
        iconRes = DesignSystemR.drawable.ic_add_list_24,
        confirmText = stringResource(DesignSystemR.string.create),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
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
private fun CreateListDialogPreview() {
    ShoppingListTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            CreateListDialog(onConfirm = {}, onDismiss = {})
        }
    }
}
