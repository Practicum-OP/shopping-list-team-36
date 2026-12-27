package ru.practicum.android.shoppinglist.feature.products.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.practicum.android.shoppinglist.core.designsystem.component.ConfirmDialog
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.feature.products.presentation.DeleteDialogState
import ru.practicum.android.shoppinglist.feature.products.presentation.ProductsIntent

/** Показывает открытый диалог экрана товаров. Остальные диалоги добавятся в своих задачах. */
@Composable
internal fun ProductsDialogHost(
    dialog: DeleteDialogState,
    onIntent: (ProductsIntent) -> Unit,
) {
    when (dialog) {
        DeleteDialogState.DeleteAll -> ConfirmDialog(
            title = stringResource(R.string.products_delete_all_products),
            onConfirm = { onIntent(ProductsIntent.Overlay.ConfirmDelete) },
            onDismiss = { onIntent(ProductsIntent.Overlay.DismissDialog) },
        )
        DeleteDialogState.DeleteBought -> ConfirmDialog(
            title = stringResource(R.string.products_delete_all_purchased_products),
            onConfirm = { onIntent(ProductsIntent.Overlay.ConfirmDelete) },
            onDismiss = { onIntent(ProductsIntent.Overlay.DismissDialog) },
        )
        is DeleteDialogState.DeleteItem -> ConfirmDialog(
            title = stringResource(R.string.products_delete_product_confirm, dialog.title),
            onConfirm = { onIntent(ProductsIntent.Overlay.ConfirmDelete) },
            onDismiss = { onIntent(ProductsIntent.Overlay.DismissDialog) },
        )
        DeleteDialogState.None -> Unit
    }
}
