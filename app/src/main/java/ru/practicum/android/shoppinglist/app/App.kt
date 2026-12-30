package ru.practicum.android.shoppinglist.app

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import ru.practicum.android.shoppinglist.app.navigation.AppNavHost
import ru.practicum.android.shoppinglist.app.presentation.RootUiState
import ru.practicum.android.shoppinglist.app.presentation.RootViewModel
import ru.practicum.android.shoppinglist.core.designsystem.theme.ShoppingListTheme
import ru.practicum.android.shoppinglist.core.model.ThemeMode

@Composable
fun App(
    modifier: Modifier = Modifier,
    viewModel: RootViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState as? RootUiState.Ready ?: return
    val darkTheme = state.themeMode == ThemeMode.DARK

    SystemBarsEffect(darkTheme = darkTheme)
    ShoppingListTheme(darkTheme = darkTheme) {
        key(state.backStackId) {
            AppNavHost(
                startSection = state.startSection,
                events = viewModel.events,
                onSectionOpen = viewModel::onSectionOpened,
                onListsVisible = viewModel::onListsVisible,
                onLogout = viewModel::onLogout,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun SystemBarsEffect(darkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(darkTheme) {
        val transparent = Color.Transparent.toArgb()
        val style = SystemBarStyle.auto(transparent, transparent) { darkTheme }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
