package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

/**
 * Хост снекбаров в цветах приложения.
 *
 * Стандартный снекбар Material 3 растягивается на всю доступную ширину и берёт инверсные
 * цвета схемы, которые в светлой теме приложения не заданы. Здесь плашка по ширине текста,
 * фон и текст из onSurface и surface, поэтому снекбар контрастный в обеих темах.
 * Длинный текст переносится в границах, которые задаёт [modifier].
 *
 * Сам хост отступов снизу не задаёт: на экране с [AppFab] их добавляет [snackbarAtFabLevel].
 *
 * @param hostState состояние, через которое экран показывает снекбары.
 * @param modifier внешний модификатор, задаёт положение и доступную ширину.
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        AppSnackbar(message = data.visuals.message)
    }
}

/**
 * Ставит снекбар внизу экрана на уровне [AppFab]: по центру её высоты, а если кнопка
 * видна, то слева от неё, чтобы не перекрывать её ни в одной ориентации.
 *
 * @param isFabVisible видна ли кнопка, рядом с которой стоит снекбар.
 */
fun Modifier.snackbarAtFabLevel(isFabVisible: Boolean): Modifier = padding(
    end = if (isFabVisible) Dimens.fabMarginHorizontal + Dimens.fabSize else 0.dp,
    bottom = Dimens.fabMarginBottom + (Dimens.fabSize - Dimens.snackbarMinHeight) / 2,
)

@Composable
private fun AppSnackbar(message: String) {
    Surface(
        modifier = Modifier.padding(horizontal = Dimens.screenHorizontalPadding),
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.snackbarElevation,
    ) {
        Text(
            modifier = Modifier
                .defaultMinSize(minHeight = Dimens.snackbarMinHeight)
                .wrapContentHeight(Alignment.CenterVertically)
                .padding(horizontal = Dimens.spacing16, vertical = Dimens.spacing8),
            text = message,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppSnackbarPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Box(modifier = Modifier.padding(vertical = Dimens.spacing16)) {
                AppSnackbar(message = "Не удалось выполнить действие")
            }
        }
    }
}
