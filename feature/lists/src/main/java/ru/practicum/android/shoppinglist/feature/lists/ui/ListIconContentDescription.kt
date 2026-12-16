package ru.practicum.android.shoppinglist.feature.lists.ui

import androidx.annotation.StringRes
import ru.practicum.android.shoppinglist.core.model.ListIcon
import ru.practicum.android.shoppinglist.feature.lists.R

@get:StringRes
val ListIcon.contentDescriptionRes: Int
    get() = when (this) {
        ListIcon.SHOPPING_CART -> R.string.lists_cd_icon_shopping_cart
        ListIcon.SHOPPING_BAG -> R.string.lists_cd_icon_shopping_bag
        ListIcon.FLORIST -> R.string.lists_cd_icon_florist
        ListIcon.TOOLS -> R.string.lists_cd_icon_tools
        ListIcon.CELEBRATION -> R.string.lists_cd_icon_celebration
        ListIcon.CAKE -> R.string.lists_cd_icon_cake
        ListIcon.REDEEM -> R.string.lists_cd_icon_redeem
        ListIcon.LIQUOR -> R.string.lists_cd_icon_liquor
        ListIcon.PETS -> R.string.lists_cd_icon_pets
        ListIcon.GATE -> R.string.lists_cd_icon_gate
        ListIcon.MEDICATION -> R.string.lists_cd_icon_medication
        ListIcon.STUDY -> R.string.lists_cd_icon_study
        ListIcon.SNOWBOARDER -> R.string.lists_cd_icon_snowboarder
        ListIcon.HOME -> R.string.lists_cd_icon_home
        ListIcon.DUMBBELL -> R.string.lists_cd_icon_dumbbell
        ListIcon.CHILD_CARE -> R.string.lists_cd_icon_child_care
        ListIcon.GAMES -> R.string.lists_cd_icon_games
        ListIcon.PALETTE -> R.string.lists_cd_icon_palette
        ListIcon.APPAREL -> R.string.lists_cd_icon_apparel
        ListIcon.DIRECTIONS_CAR -> R.string.lists_cd_icon_directions_car
        ListIcon.LUGGAGE -> R.string.lists_cd_icon_luggage
        ListIcon.PET_SUPPLIES -> R.string.lists_cd_icon_pet_supplies
        ListIcon.SELF_CARE -> R.string.lists_cd_icon_self_care
        ListIcon.PHOTO_CAMERA -> R.string.lists_cd_icon_photo_camera
        ListIcon.BOOK -> R.string.lists_cd_icon_book
        ListIcon.SELF_IMPROVEMENT -> R.string.lists_cd_icon_self_improvement
        ListIcon.MOSAIC -> R.string.lists_cd_icon_mosaic
        ListIcon.LAPTOP -> R.string.lists_cd_icon_laptop
        ListIcon.STROLLER -> R.string.lists_cd_icon_stroller
        ListIcon.LIST_ALT -> R.string.lists_cd_icon_list_alt
    }
