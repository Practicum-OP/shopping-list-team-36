package ru.practicum.android.shoppinglist.app.presentation

import ru.practicum.android.shoppinglist.core.model.ThemeMode

sealed interface RootUiState {
    data object Loading : RootUiState

    /**
     * @param startSection раздел, с которого стартует навигация; выбирается один раз за запуск.
     * @param backStackId номер back stack: меняется, если сохранённый стек не подходит к сессии.
     */
    data class Ready(
        val startSection: RootSection,
        val backStackId: Int,
        val themeMode: ThemeMode,
    ) : RootUiState
}
