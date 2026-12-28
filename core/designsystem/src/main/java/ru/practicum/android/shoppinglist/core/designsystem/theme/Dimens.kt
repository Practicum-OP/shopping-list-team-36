package ru.practicum.android.shoppinglist.core.designsystem.theme

import androidx.compose.ui.unit.dp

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
    val titleHorizontalPadding = 37.dp

    // Скругления
    val cornerRadius = 12.dp          // карточка
    val sheetCornerRadius = 16.dp     // нижний лист
    val strokeWidth = 1.dp            // рамка карточки
    val sortMenuCornerRadius = 4.dp

    // Выпадающее меню выбора сортировки
    val sortMenuWidth = 280.dp
    val sortMenuItemHeight = 56.dp
    val sortMenuShadowElevation = 3.dp

    // Иконки
    val iconSize = 24.dp
    val iconCircleSize = 40.dp
    val iconButtonSize = 48.dp

    // Верхняя панель: высота и отступ слева без кнопки "Назад" и с ней
    val topBarHeight = 64.dp
    val topBarStartPadding = spacing16
    val topBarStartPaddingWithBack = spacing4
    val topBarDividerThickness = 1.dp

    // Карточка товара
    val productCardMinHeight = 72.dp
    val productCardDividerThickness = 1.dp
    val productCardDraggedElevation = 4.dp

    // FAB
    val fabSize = 56.dp
    val fabCornerRadius = sheetCornerRadius
    val fabMarginHorizontal = spacing16
    val fabMarginBottom = spacing32

    // Bottom sheet и диалоги
    val sheetMarginHorizontal = 6.dp
    val sheetDragHandleWidth = 32.dp
    val sheetDragHandleHeight = 4.dp
    val sheetDragHandleTopPadding = spacing16
    val dialogCornerRadius = 28.dp
    val dialogContentPadding = spacing24
    val dialogButtonsSpacing = spacing8
    val dialogMaxWidth = 312.dp
    val textFieldHeight = 56.dp
    val textFieldBorderWidth = 1.dp
    val textFieldFocusedBorderWidth = 3.dp
    val buttonHeight = 40.dp

    // Иллюстрация плейсхолдера
    val placeholderImageWidth = 324.dp
    val placeholderImageHorizontalPadding = 44.dp
    val placeholderImageVerticalPadding = 106.dp
    val placeholderTextTopPadding = 48.dp

    // Иллюстрация плейсхолдера пустого поиска
    val searchPlaceholderImageWidth = 284.dp
    val searchPlaceholderTextTopPadding = spacing32

    // Заглушка ошибки
    val errorIconSize = 48.dp

    // Снекбар: минимальная высота однострочного снекбара Material 3
    val snackbarMinHeight = 48.dp
    val snackbarElevation = 6.dp
}
