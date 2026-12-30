package ru.practicum.android.shoppinglist.app.presentation

sealed interface RootEvent {
    /**
     * Сессия закончилась: нужно открыть вход и убрать остальные экраны из back stack.
     *
     * @param isSessionExpired true, если пользователь не выходил сам: нужно объяснить, почему открылся вход.
     */
    data class OpenAuth(val isSessionExpired: Boolean) : RootEvent

    /** Выйти не удалось, сессия и данные остались. */
    data object ShowLogoutError : RootEvent
}
