package ru.practicum.android.shoppinglist.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection

/**
 * Область для заглушки по центру всего экрана, а не области под верхней панелью.
 *
 * Снизу берётся такой же отступ, как сверху: центр области совпадает с центром экрана,
 * и заглушка не заезжает под панель. Боковые отступы из [innerPadding] сохраняются,
 * чтобы в горизонтальной ориентации заглушка не заходила под вырез камеры.
 *
 * @param innerPadding отступы контента от Scaffold.
 */
@Composable
fun Modifier.screenCentered(innerPadding: PaddingValues): Modifier {
    val topPadding = innerPadding.calculateTopPadding()
    val layoutDirection = LocalLayoutDirection.current
    return fillMaxSize().padding(
        start = innerPadding.calculateStartPadding(layoutDirection),
        top = topPadding,
        end = innerPadding.calculateEndPadding(layoutDirection),
        bottom = topPadding,
    )
}
