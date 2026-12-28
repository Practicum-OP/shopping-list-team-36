package ru.practicum.android.shoppinglist.core.auth.domain

interface SessionChecker {
    // auth/check; при is_valid=false - refresh. Ошибки сети сессию не завершают
    suspend fun checkSession()
}
