package ru.practicum.android.shoppinglist.app.presentation

import ru.practicum.android.shoppinglist.core.model.ThemeMode

sealed interface RootUiState {
    data object Loading : RootUiState

    data class Ready(
        val showOnboarding: Boolean,
        val themeMode: ThemeMode,
    ) : RootUiState
}
