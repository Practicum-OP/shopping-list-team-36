package ru.practicum.android.shoppinglist.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import ru.practicum.android.shoppinglist.core.designsystem.R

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
    tertiary = LightPrimary,
    onTertiary = LightOnPrimary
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
    tertiary = DarkPrimary,
    onTertiary = DarkOnPrimary
)

// Цвета вне схемы M3
@Immutable
data class ShoppingListColors(
    val settingCurrentValue: Color,
    val settingCurrentValueHighlighted: Color,
    val dividerProduct: Color,
    val cardBackground: Color,
)

private val LightShoppingListColors = ShoppingListColors(
    settingCurrentValue = LightSettingCurrentValue,
    settingCurrentValueHighlighted = LightSettingCurrentValueHighlighted,
    dividerProduct = LightDividerProduct,
    cardBackground = LightSurface,
)

private val DarkShoppingListColors = ShoppingListColors(
    settingCurrentValue = DarkSettingCurrentValue,
    settingCurrentValueHighlighted = DarkSettingCurrentValueHighlighted,
    dividerProduct = DarkDividerProduct,
    cardBackground = DarkInverseOnSurface,
)

private val LocalShoppingListColors = staticCompositionLocalOf { LightShoppingListColors }

val MaterialTheme.shoppingListColors: ShoppingListColors
    @Composable @ReadOnlyComposable
    get() = LocalShoppingListColors.current

@Composable
fun ShoppingListTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val shoppingListColors = if (darkTheme) DarkShoppingListColors else LightShoppingListColors
    val shoppingListImages = if (darkTheme) DarkShoppingListImages else LightShoppingListImages
    CompositionLocalProvider(
        LocalShoppingListColors provides shoppingListColors,
        LocalShoppingListImages provides shoppingListImages,
        LocalIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}

// Получение изображения
@Immutable
data class ShoppingListImages(
    val onboardingTitle: Int,
    val onboardingWelcome: Int,
    val emptyLists: Int,
    val emptyProducts: Int,
    val emptySearch: Int,
)

private val LightShoppingListImages = ShoppingListImages(
    onboardingTitle = R.drawable.img_onboarding_title_338x74,
    onboardingWelcome = R.drawable.img_onboarding_welcome_324x300,
    emptyLists = R.drawable.img_empty_lists_324x300,
    emptyProducts = R.drawable.img_empty_products_324x300,
    emptySearch = R.drawable.img_empty_search_285x238,
)

private val DarkShoppingListImages = ShoppingListImages(
    onboardingTitle = R.drawable.img_onboarding_title_338x74_dark,
    onboardingWelcome = R.drawable.img_onboarding_welcome_324x300_dark,
    emptyLists = R.drawable.img_empty_lists_324x300_dark,
    emptyProducts = R.drawable.img_empty_products_324x300_dark,
    emptySearch = R.drawable.img_empty_search_285x238_dark,
)

private val LocalShoppingListImages = staticCompositionLocalOf { LightShoppingListImages }

val MaterialTheme.shoppingListImages: ShoppingListImages
    @Composable @ReadOnlyComposable
    get() = LocalShoppingListImages.current

private val LocalIsDarkTheme = staticCompositionLocalOf { false }

/** Включена ли тёмная тема приложения: учитывает настройку пользователя, а не только системную тему. */
val MaterialTheme.isDarkTheme: Boolean
    @Composable @ReadOnlyComposable
    get() = LocalIsDarkTheme.current
