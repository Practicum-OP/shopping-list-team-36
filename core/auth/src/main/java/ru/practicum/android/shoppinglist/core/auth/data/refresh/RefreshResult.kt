package ru.practicum.android.shoppinglist.core.auth.data.refresh

sealed interface RefreshResult {
    data class Success(val accessToken: String) : RefreshResult

    /** Сессии больше нет: её завершил сервер или пользователь вышел сам. */
    data object SessionExpired : RefreshResult

    /** Обновить токены не получилось, но сессия и данные на месте: нет сети, сбой сервера или очистки. */
    data object NetworkError : RefreshResult
}
