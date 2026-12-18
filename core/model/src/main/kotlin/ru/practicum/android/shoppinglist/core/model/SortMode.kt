package ru.practicum.android.shoppinglist.core.model

/**
 * Хранится в БД по имени: значения не переименовывать, только добавлять.
 * На имя `ALPHABET` опирается сортировка в `ProductDao.observeByList`.
 */
enum class SortMode {
    ALPHABET,
    MANUAL,
}
