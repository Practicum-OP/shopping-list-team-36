package ru.practicum.android.shoppinglist.app.presentation

sealed interface RootEvent {
    /** Сессия закончилась: нужно открыть вход и убрать остальные экраны из back stack. */
    data object OpenAuth : RootEvent

    /** Выйти не удалось, сессия и данные остались. */
    data object ShowLogoutError : RootEvent
}
