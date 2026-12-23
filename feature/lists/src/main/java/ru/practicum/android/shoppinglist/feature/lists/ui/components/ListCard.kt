package ru.practicum.android.shoppinglist.feature.lists.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.component.IconCircle
import ru.practicum.android.shoppinglist.core.designsystem.icon.drawableRes
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListColors
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.feature.lists.R

private val cardHeight = 56.dp
private val cardElevation = 1.dp

// IconCircle - кнопка 48 dp с кругом 40 dp внутри. Отступы по 4 dp дают как в макете:
// круг в 8 dp от края карточки, текст с 56 dp.
private val iconButtonStartPadding = 4.dp
private val iconButtonEndPadding = 4.dp

/**
 * Карточка списка покупок: иконка в круге и название в одну строку.
 *
 * @param onClick тап по карточке - открыть список.
 * @param onIconClick тап по иконке - сменить иконку списка.
 * @param selected список открыт в правой панели на планшете: карточка подсвечена.
 */
@Composable
internal fun ListCard(
    title: String,
    icon: ListIcon,
    onClick: () -> Unit,
    onIconClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight),
        shape = RoundedCornerShape(Dimens.cornerRadius),
        // Не secondaryContainer: этим цветом залит круг иконки, и он слился бы с карточкой
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.shoppingListColors.cardBackground
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = cardElevation,
    ) {
        Row(
            modifier = Modifier.padding(start = iconButtonStartPadding, end = Dimens.spacing16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircle(
                iconRes = icon.drawableRes,
                onClick = onIconClick,
                contentDescription = stringResource(R.string.lists_cd_change_icon),
            )
            Spacer(Modifier.width(iconButtonEndPadding))
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListCardPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(Dimens.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacing16),
            ) {
                ListCard(title = "Продукты", icon = ListIcon.SHOPPING_CART, onClick = {}, onIconClick = {})
                ListCard(title = "Подарки на день рождения", icon = ListIcon.REDEEM, onClick = {}, onIconClick = {})
                ListCard(
                    title = "Очень длинное название списка, которое не помещается в одну строку карточки",
                    icon = ListIcon.PETS,
                    onClick = {},
                    onIconClick = {},
                )
            }
        }
    }
}
