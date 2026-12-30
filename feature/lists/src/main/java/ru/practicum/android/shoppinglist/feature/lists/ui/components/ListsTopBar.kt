package ru.practicum.android.shoppinglist.feature.lists.ui.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.isDarkTheme
import ru.practicum.android.shoppinglist.feature.lists.R
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

/**
 * Верхняя панель экрана списков: заголовок и кнопки поиска, удаления всех списков, темы и выхода.
 *
 * @param isDarkTheme включена ли тёмная тема: от неё зависят иконка и описание кнопки темы.
 * @param onSearchClick открыть поиск.
 * @param onDeleteAllClick удалить все списки.
 * @param onThemeClick переключить тему.
 * @param onLogoutClick выйти из аккаунта.
 * @param modifier внешний модификатор.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListsTopBar(
    isDarkTheme: Boolean,
    onSearchClick: () -> Unit,
    onDeleteAllClick: () -> Unit,
    onThemeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = stringResource(R.string.lists_my_lists),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            TopBarAction(
                iconRes = DesignSystemR.drawable.ic_search_24,
                contentDescription = stringResource(R.string.lists_cd_search_lists),
                onClick = onSearchClick,
            )
            TopBarAction(
                iconRes = DesignSystemR.drawable.ic_trash_24,
                contentDescription = stringResource(R.string.lists_cd_delete_all_lists),
                onClick = onDeleteAllClick,
            )
            TopBarAction(
                iconRes = if (isDarkTheme) {
                    DesignSystemR.drawable.ic_theme_day_24
                } else {
                    DesignSystemR.drawable.ic_theme_night_24
                },
                contentDescription = stringResource(
                    if (isDarkTheme) R.string.lists_cd_dark_theme_off else R.string.lists_cd_dark_theme_on,
                ),
                onClick = onThemeClick,
            )
            TopBarAction(
                iconRes = DesignSystemR.drawable.ic_logout_24,
                contentDescription = stringResource(R.string.lists_cd_logout),
                onClick = onLogoutClick,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun TopBarAction(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
        )
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListsTopBarPreview() {
    ShoppingListTheme {
        ListsTopBar(
            isDarkTheme = MaterialTheme.isDarkTheme,
            onSearchClick = {},
            onDeleteAllClick = {},
            onThemeClick = {},
            onLogoutClick = {},
        )
    }
}
