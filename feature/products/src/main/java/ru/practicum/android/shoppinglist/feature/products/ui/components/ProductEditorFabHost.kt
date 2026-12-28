package ru.practicum.android.shoppinglist.feature.products.ui.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.practicum.android.shoppinglist.core.designsystem.component.AppFab
import ru.practicum.android.shoppinglist.core.designsystem.component.fabListReservedHeight
import ru.practicum.android.shoppinglist.core.designsystem.theme.Dimens
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.feature.products.R
import ru.practicum.android.shoppinglist.core.designsystem.R as DesignSystemR

private const val EDITOR_SCRIM_ALPHA = 0.32f

/**
 * FAB редактора товара вместе с затемнением и нижним листом.
 *
 * В свёрнутом состоянии FAB стоит в правом нижнем углу, в 16 dp от края и
 * 32 dp выше системной навигации. При открытии лист выезжает снизу, а FAB
 * поднимается вместе с ним, оставаясь в 32 dp выше листа. Клавиатура
 * поднимает FAB и лист вместе, поэтому FAB остаётся виден.
 *
 * Хост занимает весь экран и рисует только оверлей: затемнение, FAB и лист.
 * Семантику фона под оверлеем скрывает экран, в котором используется хост.
 *
 * @param isEditorOpen открыт лист или нет.
 * @param onFabClick действие по нажатию на FAB.
 * @param onDismiss закрытие по нажатию на затемнение или системной кнопке «Назад».
 * @param modifier внешний модификатор.
 * @param snackbar снекбар слева от FAB. Стоит здесь, а не на экране под хостом, чтобы открытая
 * форма с затемнением и клавиатура его не перекрывали.
 * @param sheet содержимое нижнего листа без собственного фона.
 * Фон, скругление и отступ от системной навигации задаёт хост.
 */
@Composable
internal fun ProductEditorFabHost(
    isEditorOpen: Boolean,
    onFabClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    snackbar: @Composable () -> Unit = {},
    sheet: @Composable () -> Unit,
) {
    BackHandler(enabled = isEditorOpen) { onDismiss() }

    val editorPaneTitle = stringResource(R.string.products_add_new_product)
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val navigationBarsBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val dockInset by animateDpAsState(
        targetValue = if (isEditorOpen) 0.dp else navigationBarsBottom,
        label = "fabDockInset",
    )

    Box(modifier = modifier.fillMaxSize()) {
        EditorScrim(
            visible = isEditorOpen,
            onDismiss = onDismiss,
            modifier = Modifier.matchParentSize(),
        )
        FabWithSheetColumn(
            isEditorOpen = isEditorOpen,
            onFabClick = onFabClick,
            dockInset = dockInset,
            editorPaneTitle = editorPaneTitle,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(horizontalSafe),
            snackbar = snackbar,
            sheet = sheet,
        )
    }
}

@Composable
private fun EditorScrim(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = EDITOR_SCRIM_ALPHA))
                .pointerInput(onDismiss) {
                    detectTapGestures(onTap = { onDismiss() })
                },
        )
    }
}

@Composable
private fun FabWithSheetColumn(
    isEditorOpen: Boolean,
    onFabClick: () -> Unit,
    dockInset: Dp,
    editorPaneTitle: String,
    snackbar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    sheet: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Над клавиатурой поднимаемся только вместе со своей формой. Клавиатуру может открыть
            // и чужой диалог, например создание списка в соседней панели на планшете,
            // тогда кнопка остаётся на месте, как FAB экрана списков.
            .then(if (isEditorOpen) Modifier.imePadding() else Modifier)
            .then(
                if (isEditorOpen) {
                    Modifier.semantics {
                        isTraversalGroup = true
                        paneTitle = editorPaneTitle
                    }
                } else {
                    Modifier
                }
            ),
    ) {
        EditorFab(
            isEditorOpen = isEditorOpen,
            onClick = onFabClick,
            snackbar = snackbar,
        )
        Spacer(modifier = Modifier.height(Dimens.fabMarginBottom))
        EditorSheet(
            isEditorOpen = isEditorOpen,
            sheet = sheet,
        )
        Spacer(modifier = Modifier.height(dockInset))
    }
}

@Composable
private fun EditorFab(
    isEditorOpen: Boolean,
    onClick: () -> Unit,
    snackbar: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = Dimens.fabMarginHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) { snackbar() }
        AppFab(
            icon = painterResource(
                if (isEditorOpen) {
                    DesignSystemR.drawable.ic_check_mark_24
                } else {
                    DesignSystemR.drawable.ic_plus_24
                },
            ),
            contentDescription = stringResource(
                if (isEditorOpen) {
                    R.string.products_cd_save_product
                } else {
                    R.string.products_cd_add_product
                },
            ),
            onClick = onClick,
        )
    }
}

@Composable
private fun EditorSheet(
    isEditorOpen: Boolean,
    sheet: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = isEditorOpen,
        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.sheetMarginHorizontal)
                // Перехватываем касания по пустым местам листа, чтобы они не доходили до scrim под ним.
                .pointerInput(Unit) {},
            shape = RoundedCornerShape(
                topStart = Dimens.sheetCornerRadius,
                topEnd = Dimens.sheetCornerRadius,
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                sheet()
            }
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProductEditorFabHostClosedPreview() {
    ProductEditorPreview(isEditorOpen = false)
}

@Preview(name = "Light", showBackground = true, widthDp = 412)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProductEditorFabHostOpenPreview() {
    ProductEditorPreview(isEditorOpen = true)
}

@Composable
private fun ProductEditorPreview(isEditorOpen: Boolean) {
    ShoppingListTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            ProductEditorPreviewBackground(
                modifier = if (isEditorOpen) {
                    Modifier.clearAndSetSemantics {}
                } else {
                    Modifier
                },
            )
            ProductEditorFabHost(
                isEditorOpen = isEditorOpen,
                onFabClick = {},
                onDismiss = {},
                sheet = { ProductEditorPreviewSheet() },
            )
        }
    }
}

@Composable
private fun ProductEditorPreviewBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = stringResource(R.string.products),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = Dimens.screenHorizontalPadding,
                    top = Dimens.spacing32,
                ),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = Dimens.screenHorizontalPadding,
                    end = Dimens.screenHorizontalPadding,
                    bottom = fabListReservedHeight(),
                ),
            shape = RoundedCornerShape(Dimens.cornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = stringResource(R.string.products_product),
                modifier = Modifier.padding(Dimens.spacing16),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ProductEditorPreviewSheet() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.spacing24),
    ) {
        Text(
            text = stringResource(R.string.products_add_new_product),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.products_product),
            modifier = Modifier.padding(top = Dimens.spacing16),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
