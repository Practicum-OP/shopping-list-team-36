package ru.practicum.android.shoppinglist.core.database.cleaner

/**
 * Очищает пользовательские данные при выходе из аккаунта и истечении сессии:
 * списки, товары и подсказки имён товаров. Настройки (тема, онбординг) не трогает.
 */
fun interface UserDataCleaner {

    /** Удаляет данные в одной транзакции; на пустой базе и при повторном вызове ничего не делает. */
    suspend fun clearUserData()
}
