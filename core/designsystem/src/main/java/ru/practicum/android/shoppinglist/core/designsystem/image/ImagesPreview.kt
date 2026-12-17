package ru.practicum.android.shoppinglist.core.designsystem.image

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages

private val PreviewWidth = 412.dp

@Preview(name = "Light", heightDp = 1350, showBackground = true)
@Preview(name = "Dark", heightDp = 1350, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ImagesPreview() {
    ShoppingListTheme {
        Surface(
            modifier = Modifier.width(PreviewWidth),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painter = painterResource(MaterialTheme.shoppingListImages.onboardingTitle),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(MaterialTheme.shoppingListImages.onboardingWelcome),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(MaterialTheme.shoppingListImages.emptySearch),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(MaterialTheme.shoppingListImages.emptyLists),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(MaterialTheme.shoppingListImages.emptyProducts),
                    contentDescription = null
                )
            }
        }
    }
}
