package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

/**
 * Общий диалог подтверждения удаления.
 *
 * Компонент отвечает за внешний вид и стандартное поведение диалога: показывается
 * поверх экрана, закрывается системной кнопкой «Назад» и не закрывается кликом
 * вне карточки. Само удаление и закрытие после подтверждения выполняет экран,
 * в который встроен диалог.
 *
 * @param title заголовок с вопросом.
 * @param onConfirm вызывается при нажатии «Удалить».
 * @param confirmText текст кнопки подтверждения; по умолчанию «Удалить».
 * @param dismissText текст кнопки отмены; по умолчанию «Отмена».
 * @param onDismiss вызывается при нажатии «Отмена» или системной кнопки «Назад».
 */
@Composable
fun AppDeleteDialog(
    title: String,
    onConfirm: () -> Unit,
    confirmText: String = stringResource(R.string.delete),
    dismissText: String = stringResource(R.string.cancel),
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        AppDeleteDialogContent(
            title = title,
            onConfirm = onConfirm,
            confirmText = confirmText,
            dismissText = dismissText,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun AppDeleteDialogContent(
    title: String,
    onConfirm: () -> Unit,
    confirmText: String,
    dismissText: String,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacing16),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = Dimens.dialogMaxWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.dialogCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(Dimens.dialogContentPadding)) {
                AppDeleteDialogHeader(title = title)
                AppDeleteDialogActions(
                    confirmText = confirmText,
                    dismissText = dismissText,
                    onConfirm = onConfirm,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun AppDeleteDialogHeader(title: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_warning_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center, // + import androidx.compose.ui.text.style.TextAlign
        )
    }
}

@Composable
private fun AppDeleteDialogActions(
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.dialogContentPadding),
        horizontalArrangement = Arrangement.spacedBy(
            space = Dimens.dialogButtonsSpacing,
            alignment = Alignment.End,
        ),
    ) {
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Text(
                text = dismissText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Button(
            onClick = onConfirm,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Text(
                text = confirmText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppDeleteDialogPreview() {
    ShoppingListTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            AppDeleteDialog(
                title = "Удалить все списки?",
                onConfirm = {}
            ) { }
        }
    }
}
