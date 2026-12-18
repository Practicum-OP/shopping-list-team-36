package ru.practicum.android.shoppinglist.core.model

/** Хранится в БД по имени: значения не переименовывать, только добавлять. */
enum class MeasureUnit(val step: Double) {
    PIECE(step = 1.0),
    KILOGRAM(step = 0.5),
    LITER(step = 0.5),
    MILLILITER(step = 50.0),
    GRAM(step = 50.0),
    PACK(step = 1.0),
    PACKET(step = 1.0),
}
