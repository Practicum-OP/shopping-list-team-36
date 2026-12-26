package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme

private const val DEFAULT_SHOW_DELAY_MS = 300L

/**
 * Индикатор загрузки по центру области.
 *
 * Появляется с задержкой: данные из локальной БД обычно приходят быстрее,
 * и спиннер не мелькает на один кадр.
 *
 * @param modifier внешний модификатор, задаёт область, в которой индикатор по центру.
 * @param showDelayMillis через сколько миллисекунд показать индикатор.
 */
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    showDelayMillis: Long = DEFAULT_SHOW_DELAY_MS,
) {
    var isVisible by remember { mutableStateOf(showDelayMillis <= 0L) }
    LaunchedEffect(showDelayMillis) {
        delay(showDelayMillis)
        isVisible = true
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isVisible) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412, heightDp = 400)
@Preview(
    name = "Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 400,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LoadingIndicatorPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            LoadingIndicator(modifier = Modifier.fillMaxSize(), showDelayMillis = 0L)
        }
    }
}
