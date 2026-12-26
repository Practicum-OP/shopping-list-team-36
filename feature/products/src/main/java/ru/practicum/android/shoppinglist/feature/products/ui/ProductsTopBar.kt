package ru.practicum.android.shoppinglist.feature.products.ui

import android.content.res.Configuration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR


/**
 * @param listTitle название списка.
 * @param onBackClick кнопка назад; `null` прячет её, например в правой панели на планшете.
 * @param onMenuClick открыть меню.
 * @param modifier внешний модификатор.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProductsTopBar(
    listTitle: String,
    onBackClick: (() -> Unit)?,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        navigationIcon = {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(DesignSystemR.drawable.ic_arrow_back_24),
                        contentDescription = stringResource(R.string.products_cd_click_back)
                    )
                }
            }
        },
        title = {
            Text(
                text = listTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            IconButton(onClick = onMenuClick) {
                Icon(
                    painter = painterResource(DesignSystemR.drawable.ic_menu_24),
                    contentDescription = stringResource(R.string.products_cd_open_menu),
                )
            }
        }
    )
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProductsTopBarPreview() {
    ShoppingListTheme {
        ProductsTopBar(
            listTitle = "Продукты",
            onBackClick = {},
            onMenuClick = {},
        )
    }
}
