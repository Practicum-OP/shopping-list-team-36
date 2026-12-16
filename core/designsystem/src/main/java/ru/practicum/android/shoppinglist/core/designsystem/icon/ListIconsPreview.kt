package ru.practicum.android.shoppinglist.core.designsystem.icon

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.component.IconCircle
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.model.ListIcon

private val PreviewWidth = 412.dp

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListIconsPreview() {
    ShoppingListTheme {
        val isDarkTheme = isSystemInDarkTheme()

        Surface(
            modifier = Modifier.width(PreviewWidth),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ListsTopBar(isDarkTheme = isDarkTheme)
                ListIconPickerSheet()
            }
        }
    }
}

@Composable
private fun ListsTopBar(isDarkTheme: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Мои списки",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            TopBarIcon(iconRes = R.drawable.ic_search_24, contentDescription = "Поиск")
            TopBarIcon(iconRes = R.drawable.ic_trash_24, contentDescription = "Удалить все списки")
            TopBarIcon(
                iconRes = if (isDarkTheme) R.drawable.ic_theme_day_24 else R.drawable.ic_theme_night_24,
                contentDescription = "Сменить тему",
            )
        }
    }
}

@Composable
private fun TopBarIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String,
) {
    IconButton(onClick = {}) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ListIconPickerSheet() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .padding(vertical = 16.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    ),
            )
            Column(
                modifier = Modifier.padding(top = 24.dp, start = 40.dp, end = 40.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ListIcon.entries.chunked(IconColumns).forEach { rowIcons ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        rowIcons.forEach { icon ->
                            IconCircle(
                                iconRes = icon.drawableRes,
                                onClick = {},
                                circleSize = 40.dp,
                                iconSize = 24.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val IconColumns = 5
