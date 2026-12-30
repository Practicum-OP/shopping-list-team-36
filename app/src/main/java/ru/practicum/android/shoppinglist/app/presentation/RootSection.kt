package ru.practicum.android.shoppinglist.app.presentation

/** Раздел приложения: с него начинается запуск и по нему сверяется восстановленный back stack. */
enum class RootSection {
    ONBOARDING,

    /** Вход, регистрация и восстановление пароля. */
    AUTH,

    /** Списки и товары. */
    LISTS,
}
