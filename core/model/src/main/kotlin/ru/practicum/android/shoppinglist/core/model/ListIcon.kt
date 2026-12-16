package ru.practicum.android.shoppinglist.core.model

/** Ключи — стабильный контракт с БД. Значения не переименовывать, только добавлять. */
enum class ListIcon {
    SHOPPING_CART,
    SHOPPING_BAG,
    FLORIST,
    TOOLS,
    CELEBRATION,
    CAKE,
    REDEEM,
    LIQUOR,
    PETS,
    GATE,
    MEDICATION,
    STUDY,
    SNOWBOARDER,
    HOME,
    DUMBBELL,
    CHILD_CARE,
    GAMES,
    PALETTE,
    APPAREL,
    DIRECTIONS_CAR,
    LUGGAGE,
    PET_SUPPLIES,
    SELF_CARE,
    PHOTO_CAMERA,
    BOOK,
    SELF_IMPROVEMENT,
    MOSAIC,
    LAPTOP,
    STROLLER,
    LIST_ALT;

    companion object {
        val DEFAULT: ListIcon = SHOPPING_CART

        fun fromKey(key: String?): ListIcon =
            entries.firstOrNull { it.name == key } ?: DEFAULT
    }
}
