package ru.practicum.android.shoppinglist.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    // Поверхности
    background = LightSurface,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,

    // Акцент
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    inversePrimary = LightInversePrimary,

    // Вторичный акцент
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,

    // Границы и затемнение
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    scrim = LightScrim,
    surfaceDim = LightSurfaceDim,

    // Цвета не используются в макете, но нужны для схемы Material 3,
    // чтобы стандартные компоненты (Button, TextField, Checkbox) были в цветах приложения
    surfaceVariant = LightSurfaceContainerHigh,
    surfaceContainerLowest = LightSurface,
    secondary = LightPrimary,
    onSecondary = LightOnPrimary,
    surfaceTint = LightPrimary,
)

private val DarkColorScheme = darkColorScheme(
    // Поверхности
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,

    // Акцент
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = DarkInversePrimary,
    inverseOnSurface = DarkInverseOnSurface,

    // Вторичный акцент
    secondary = DarkSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,

    // Границы и затемнение
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    scrim = DarkScrim,
    surfaceDim = DarkSurfaceDim,

    // Цвета не используются в макете, но нужны для схемы Material 3,
    // чтобы стандартные компоненты (Button, TextField, Checkbox) были в цветах приложения
    surfaceVariant = DarkSurfaceContainerHigh,
    onSecondary = DarkOnPrimary,
    surfaceTint = DarkPrimary,
)

// Цвета вне схемы M3
data class ShoppingListColors(
    val settingCurrentValue: Color,
    val dividerProduct: Color,
)

private val LightShoppingListColors = ShoppingListColors(
    settingCurrentValue = LightSettingCurrentValue,
    dividerProduct = LightDividerProduct,
)

private val DarkShoppingListColors = ShoppingListColors(
    settingCurrentValue = DarkSettingCurrentValue,
    dividerProduct = DarkDividerProduct,
)

internal val LocalShoppingListColors = staticCompositionLocalOf { LightShoppingListColors }

val MaterialTheme.shoppingListColors: ShoppingListColors
    @Composable @ReadOnlyComposable
    get() = LocalShoppingListColors.current

// Для диалогов использовать эти цвета.
data class DialogColors(
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val secondary: Color,
    val onPrimary: Color,
    val onSecondaryContainer: Color,
    val secondaryContainer: Color,
    val surface: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerLowest: Color,
)

private val LightDialogColors = DialogColors(
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    secondary = LightPrimary,
    onPrimary = LightOnPrimary,
    onSecondaryContainer = LightOnSecondaryContainer,
    secondaryContainer = LightSecondaryContainer,
    surface = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerLowest = LightSurface,
)

private val DarkDialogColors = DialogColors(
    onSurface = DarkDialogOnSurface,
    onSurfaceVariant = DarkDialogOnSurfaceVariant,
    secondary = DarkDialogSecondary,
    onPrimary = DarkDialogOnPrimary,
    onSecondaryContainer = DarkDialogOnSecondaryContainer,
    secondaryContainer = DarkDialogSecondaryContainer,
    surface = DarkDialogSurface,
    surfaceContainerHigh = DarkDialogSurfaceContainerHigh,
    surfaceContainerLowest = DarkDialogSurfaceContainerLowest,
)

internal val LocalDialogColors = staticCompositionLocalOf { LightDialogColors }

val MaterialTheme.dialogColors: DialogColors
    @Composable @ReadOnlyComposable
    get() = LocalDialogColors.current

@Composable
fun ShoppingListTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val soft = if (darkTheme) DarkDialogColors else LightDialogColors
    CompositionLocalProvider(
        LocalShoppingListColors provides if (darkTheme) DarkShoppingListColors else LightShoppingListColors,
        LocalDialogColors provides soft,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
