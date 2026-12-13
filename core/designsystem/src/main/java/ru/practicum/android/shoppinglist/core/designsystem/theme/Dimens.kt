package ru.practicum.android.shoppinglist.core.designsystem.theme


import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Общие размеры
object Dimens {

    // Шкала отступов
    val spacing4 = 4.dp
    val spacing8 = 8.dp
    val spacing12 = 12.dp
    val spacing16 = 16.dp
    val spacing24 = 24.dp
    val spacing32 = 32.dp

    // Боковой отступ экрана
    val screenHorizontalPadding = spacing16

    // Скругления
    val cornerRadius = 12.dp          // карточка
    val sheetCornerRadius = 16.dp     // нижний лист, FAB
    val strokeWidth = 1.dp            // рамка карточки

    // Иконки
    val iconSize = 24.dp
    val iconCircleSize = 40.dp
    val iconButtonSize = 48.dp

    // Верхняя панель: высота и отступ слева без кнопки "Назад" и с ней
    val topBarHeight = 64.dp
    val topBarStartPadding = spacing16
    val topBarStartPaddingWithBack = spacing4
    val topBarDividerThickness = 1.dp

    // Поле поиска
    val searchFieldHeight = 72.dp

    // Чип выбора продуктов
    val chipHeight = 24.dp
    val chipVerticalPadding = spacing24
    val chipHorizontalPadding = spacing16

    // Карточка списка
    val listItemHeight = 56.dp
    val listItemLogoSize = iconCircleSize
    val listItemSpacing = 8.dp

    // Карточка продуктов
    val productItemHeight = 72.dp
    val dividerThickness = 1.dp
    val listItemIconTextSpacing = spacing16

    // FAB
    val fabSize = 56.dp
    val fabCornerRadius = cornerRadius
    val fabMarginHorizontal = spacing16
    val fabMarginBottom = spacing32

    // Bottom sheet и диалоги
    val sheetDragHandleWidth = 32.dp
    val sheetDragHandleHeight = 4.dp
    val sheetDragHandleTopPadding = spacing16
    val dialogCornerRadius = 28.dp
    val dialogContentPadding = spacing24
    val dialogButtonsSpacing = spacing8
    val textFieldHeight = 56.dp
    val textFieldBorderWidth = 1.dp
    val textFieldFocusedBorderWidth = 3.dp
    val buttonHeight = 40.dp

    // Иконки в сетке
    val iconGridSpacing = 16.dp

    // Иллюстрация плейсхолдера, отступ до текста под ней и максимальная ширина текста
    val placeholderImageWidth = 324.dp
    val placeholderImageHeight = 300.dp
    val placeholderTextTopPadding = spacing32
    val placeholderTextMaxWidth = 284.dp

    // Размеры текста: размер / высота строки
    val textSize16 = 16.sp
    val lineHeight24 = 24.sp
    val textSize14 = 14.sp
    val lineHeight20 = 20.sp
    val textSize22 = 22.sp
    val lineHeight28 = 28.sp
    val textSize24 = 24.sp
    val lineHeight32 = 32.sp
    val textSize12 = 12.sp
    val lineHeight16 = 16.sp
}
