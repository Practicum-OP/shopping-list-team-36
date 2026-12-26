package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

/**
 * Заглушка ошибки загрузки: иконка, заголовок, пояснение и кнопка «Повторить» по центру.
 *
 * Макета нет, поэтому вид стандартный, в цветах приложения.
 * Если по высоте не хватает места, содержимое прокручивается.
 *
 * @param title заголовок.
 * @param onRetry вызывается при нажатии «Повторить».
 * @param modifier внешний модификатор, задаёт область, в которой заглушка по центру.
 * @param description пояснение под заголовком.
 */
@Composable
fun ErrorMessage(
    title: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = stringResource(R.string.error_load_description),
) {
    // Box центрирует, когда содержимое помещается; иначе Column прокручивается в его границах
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        ErrorMessageContent(
            title = title,
            description = description,
            onRetry = onRetry,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.placeholderImageHorizontalPadding, vertical = Dimens.spacing24),
        )
    }
}

@Composable
private fun ErrorMessageContent(
    title: String,
    description: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            modifier = Modifier.size(Dimens.errorIconSize),
            painter = painterResource(R.drawable.ic_warning_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            modifier = Modifier
                .widthIn(max = Dimens.placeholderImageWidth)
                .fillMaxWidth()
                .padding(top = Dimens.spacing24),
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            modifier = Modifier
                .widthIn(max = Dimens.placeholderImageWidth)
                .fillMaxWidth()
                .padding(top = Dimens.spacing8),
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Button(
            modifier = Modifier.padding(top = Dimens.spacing24),
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(text = stringResource(R.string.retry), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412, heightDp = 600)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 600,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ErrorMessagePreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ErrorMessage(
                title = "Не удалось загрузить списки",
                onRetry = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
