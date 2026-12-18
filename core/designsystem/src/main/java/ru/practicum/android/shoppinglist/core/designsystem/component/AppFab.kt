package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

/**
 * Компонент отвечает только за внешний вид. Отступы и поведение задают экраны, в которые встроен FAB.
 *
 * @param icon иконка FAB.
 * @param contentDescription описание для TalkBack.
 * @param onClick действие по нажатию.
 * @param modifier внешний модификатор.
 * @param containerColor цвет подложки; по умолчанию `primaryContainer`.
 * @param contentColor цвет иконки; по умолчанию `onPrimaryContainer`.
 */
@Composable
fun AppFab(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(Dimens.fabSize),
        shape = RoundedCornerShape(Dimens.fabCornerRadius),
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(Dimens.iconSize),
        )
    }
}

/**
 * Полный нижний отступ под FAB для списков с учётом системной навигации.
 *
 * Использовать как единственный нижний отступ контента списка: не складывать
 * с `navigationBarsPadding()` или нижним inset от `Scaffold`, чтобы не удвоить отступ.
 * Уже поглощённые родителем insets не учитываются повторно; если экран использует
 * `Scaffold`, применяй к контенту `consumeWindowInsets(innerPadding)`.
 */
@Composable
fun fabListReservedHeight(): Dp =
    Dimens.fabSize +
        Dimens.fabMarginBottom +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppFabPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = Dimens.fabMarginHorizontal,
                        vertical = Dimens.fabMarginBottom
                    ),
                contentAlignment = Alignment.CenterEnd,
            ) {
                AppFab(
                    icon = painterResource(R.drawable.ic_plus_24),
                    contentDescription = stringResource(R.string.cd_fab_add),
                    onClick = {},
                )
            }
        }
    }
}
