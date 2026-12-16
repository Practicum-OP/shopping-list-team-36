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
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

private val PreviewWidth = 412.dp

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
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
                    painter = painterResource(id = R.drawable.img_app_name_74x338),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_welcome),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(id = R.drawable.img_empty_search),
                    contentDescription = null
                )
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ImagesPreviewLists() {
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
                    painter = painterResource(id = R.drawable.img_app_name_74x338),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(id = R.drawable.img_empty_no_lists),
                    contentDescription = null
                )

                Image(
                    painter = painterResource(id = R.drawable.img_empty_no_products),
                    contentDescription = null
                )
            }
        }
    }
}
