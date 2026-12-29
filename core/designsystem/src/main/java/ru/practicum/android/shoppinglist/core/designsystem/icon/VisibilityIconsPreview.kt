package ru.practicum.android.shoppinglist.core.designsystem.icon

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

@Preview(name = "Light", showBackground = true, widthDp = 120)
@Preview(name = "Dark", showBackground = true, widthDp = 120, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VisibilityIconsPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.padding(Dimens.spacing16),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacing16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_visibility_24),
                    contentDescription = "Показать пароль",
                    modifier = Modifier.size(Dimens.iconSize),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_visibility_off_24),
                    contentDescription = "Скрыть пароль",
                    modifier = Modifier.size(Dimens.iconSize),
                )
            }
        }
    }
}
