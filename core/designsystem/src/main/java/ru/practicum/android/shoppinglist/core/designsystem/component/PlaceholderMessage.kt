package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.designsystem.theme.shoppingListImages

/**
 * Заглушка пустого состояния: иллюстрация, заголовок и описание по центру.
 *
 * Иллюстрация сжимается, если по высоте не хватает места, текст всегда виден.
 * Положение на экране задаёт вызывающий код через [modifier].
 *
 * @param imageRes иллюстрация; декоративная, TalkBack читает только текст.
 * @param title заголовок.
 * @param description пояснение под заголовком.
 * @param modifier внешний модификатор.
 * @param contentMaxWidth максимальная ширина иллюстрации и текста.
 * @param textTopPadding отступ от иллюстрации до заголовка.
 */
@Composable
fun PlaceholderMessage(
    @DrawableRes imageRes: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp = Dimens.placeholderImageWidth,
    textTopPadding: Dp = Dimens.placeholderTextTopPadding,
) {
    Column(
        modifier = modifier.padding(horizontal = Dimens.placeholderImageHorizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth(),
            painter = painterResource(imageRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
        )

        Text(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth()
                .padding(top = textTopPadding),
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Text(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth()
                .padding(top = Dimens.spacing8),
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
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
private fun PlaceholderMessagePreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            PlaceholderMessage(
                imageRes = MaterialTheme.shoppingListImages.emptyLists,
                title = "У вас пока нет списков",
                description = "Нажмите на кнопку + ниже, чтобы создать свой первый список",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
