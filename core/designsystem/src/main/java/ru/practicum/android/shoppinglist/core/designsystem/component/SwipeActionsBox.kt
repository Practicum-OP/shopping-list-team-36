package ru.practicum.android.shoppinglist.core.designsystem.component

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import kotlin.math.roundToInt

/** Доля ширины карточки, после которой отпущенный свайп считается свайпом до конца. */
private const val FULL_SWIPE_FRACTION = 0.6f

/** Скорость броска влево (px/s), при которой карточка открывается, даже если сдвинута меньше чем наполовину. */
private const val OPEN_FLING_VELOCITY = 1_000f

/**
 * Обёртка для свайпа влево: карточка [content] сдвигается и открывает [actions] справа.
 *
 * Состояние «открыто» хранит вызывающий код, чтобы одновременно был открыт только один свайп:
 * при начале свайпа приходит `onOpenChange(true)`, при закрытии — `onOpenChange(false)`.
 * Если тянуть карточку дальше [FULL_SWIPE_FRACTION] ширины, вместо [actions] по центру
 * появляется [fullSwipeAction]; если отпустить её там, вызывается [onFullSwipe],
 * а карточка возвращается на место.
 *
 * Пока [isFullSwipeHeld] включён, карточка остаётся сдвинутой до конца с [fullSwipeAction] по центру,
 * например пока открыт диалог подтверждения удаления. После выключения она возвращается на место.
 *
 * Кнопки действий скрыты от TalkBack, пока свайп закрыт. Для TalkBack
 * действия стоит продублировать через `customActions` на [content].
 *
 * @param isOpen открыт ли свайп.
 * @param onOpenChange свайп начат или закрыт.
 * @param onFullSwipe карточку смахнули до конца.
 * @param actions кнопки действий, например [SwipeActionButton].
 * @param fullSwipeAction кнопка, которая показывается при свайпе до конца.
 * @param modifier внешний модификатор.
 * @param isFullSwipeHeld держать ли карточку сдвинутой до конца.
 * @param content карточка.
 */
@Composable
fun SwipeActionsBox(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onFullSwipe: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    fullSwipeAction: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isFullSwipeHeld: Boolean = false,
    content: @Composable () -> Unit,
) {
    val gapPx = with(LocalDensity.current) { Dimens.spacing16.toPx() }
    var actionsWidthPx by remember { mutableIntStateOf(0) }
    var offsetPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthPx = constraints.maxWidth.toFloat()
        val revealPx = actionsWidthPx + gapPx
        val fullSwipePx = widthPx * FULL_SWIPE_FRACTION
        val isRevealed by remember { derivedStateOf { offsetPx < 0f } }
        val isFullSwipe by remember(fullSwipePx) { derivedStateOf { offsetPx < -fullSwipePx } }

        LaunchedEffect(isOpen, isDragging, revealPx, isFullSwipeHeld, widthPx) {
            if (isDragging) return@LaunchedEffect
            val target = restOffset(isFullSwipeHeld, isOpen, widthPx, revealPx)
            animate(initialValue = offsetPx, targetValue = target) { value, _ -> offsetPx = value }
        }

        SwipeActionsLayer(
            showActions = isRevealed && !isFullSwipe,
            showFullSwipeAction = isFullSwipe,
            onActionsWidthChange = { actionsWidthPx = it },
            actions = actions,
            fullSwipeAction = fullSwipeAction,
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        offsetPx = (offsetPx + delta).coerceIn(-widthPx, 0f)
                    },
                    onDragStarted = {
                        isDragging = true
                        onOpenChange(true)
                    },
                    onDragStopped = { velocity ->
                        val target = settleTarget(offsetPx, velocity, revealPx, fullSwipePx)
                        if (target == SwipeTarget.FullSwipe) onFullSwipe()
                        onOpenChange(target == SwipeTarget.Open)
                        isDragging = false
                    },
                ),
        ) {
            content()
        }
    }
}

/**
 * Слой под карточкой. Кнопки всегда в разметке, чтобы знать их ширину до первого свайпа,
 * но скрыты и недоступны TalkBack, пока свайп закрыт или идёт свайп до конца.
 */
@Composable
private fun BoxScope.SwipeActionsLayer(
    showActions: Boolean,
    showFullSwipeAction: Boolean,
    onActionsWidthChange: (Int) -> Unit,
    actions: @Composable RowScope.() -> Unit,
    fullSwipeAction: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .onSizeChanged { onActionsWidthChange(it.width) }
            .graphicsLayer { alpha = if (showActions) 1f else 0f }
            .then(if (showActions) Modifier else Modifier.clearAndSetSemantics {}),
        verticalAlignment = Alignment.CenterVertically,
        content = actions,
    )
    if (showFullSwipeAction) {
        Box(modifier = Modifier.align(Alignment.Center)) {
            fullSwipeAction()
        }
    }
}

private enum class SwipeTarget { Closed, Open, FullSwipe }

/** Сдвиг карточки в покое: до конца, пока свайп удержан, на ширину кнопок, пока открыт, иначе на месте. */
private fun restOffset(isFullSwipeHeld: Boolean, isOpen: Boolean, widthPx: Float, revealPx: Float): Float =
    when {
        isFullSwipeHeld -> -widthPx
        isOpen -> -revealPx
        else -> 0f
    }

/** Куда встать карточке после того, как её отпустили. */
private fun settleTarget(offsetPx: Float, velocity: Float, revealPx: Float, fullSwipePx: Float): SwipeTarget =
    when {
        offsetPx < -fullSwipePx -> SwipeTarget.FullSwipe
        offsetPx < -revealPx / 2 || velocity < -OPEN_FLING_VELOCITY -> SwipeTarget.Open
        else -> SwipeTarget.Closed
    }

/**
 * Кнопка действия свайпа: круг 40 dp и иконка 24 dp.
 *
 * @param iconRes иконка.
 * @param contentDescription описание для TalkBack.
 * @param onClick действие по нажатию.
 * @param modifier внешний модификатор.
 * @param isFilled залитая кнопка для свайпа до конца: круг `primary`, иконка `onPrimary`.
 * Иначе круг `surfaceContainerHighest`, иконка `primary`.
 * @param circleColor цвет круга.
 * @param iconTintColor цвет иконки,
 */
@Composable
fun SwipeActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    circleColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    iconTintColor: Color =  MaterialTheme.colorScheme.primary,
) {
    val colorScheme = MaterialTheme.colorScheme
    IconCircle(
        iconRes = iconRes,
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier,
        circleColor = if (isFilled) colorScheme.primary else circleColor,
        iconTint = if (isFilled) colorScheme.onPrimary else iconTintColor,
    )
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwipeActionsBoxPreview() {
    ShoppingListTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            SwipeActionsBox(
                isOpen = true,
                onOpenChange = {},
                onFullSwipe = {},
                actions = {
                    SwipeActionButton(R.drawable.ic_content_edit_24, "Переименовать", onClick = {})
                    SwipeActionButton(R.drawable.ic_content_copy_24, "Копировать", onClick = {})
                    SwipeActionButton(R.drawable.ic_trash_24, "Удалить", onClick = {})
                },
                fullSwipeAction = {
                    SwipeActionButton(R.drawable.ic_trash_24, "Удалить", onClick = {}, isFilled = true)
                },
                modifier = Modifier.padding(Dimens.screenHorizontalPadding),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(Dimens.cornerRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Dimens.spacing16),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "Продукты")
                    }
                }
            }
        }
    }
}
