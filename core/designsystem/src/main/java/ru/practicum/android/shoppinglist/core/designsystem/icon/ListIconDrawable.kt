package ru.practicum.android.shoppinglist.core.designsystem.icon

import androidx.annotation.DrawableRes
import ru.practicum.android.shoppinglist.core.designsystem.R
import ru.practicum.android.shoppinglist.core.model.ListIcon

@get:DrawableRes
val ListIcon.drawableRes: Int
    get() = when (this) {
        ListIcon.SHOPPING_CART -> R.drawable.ic_list_shopping_cart_24
        ListIcon.SHOPPING_BAG -> R.drawable.ic_list_shopping_bag_24
        ListIcon.FLORIST -> R.drawable.ic_list_florist_24
        ListIcon.TOOLS -> R.drawable.ic_list_tools_24
        ListIcon.CELEBRATION -> R.drawable.ic_list_celebration_24
        ListIcon.CAKE -> R.drawable.ic_list_cake_24
        ListIcon.REDEEM -> R.drawable.ic_list_redeem_24
        ListIcon.LIQUOR -> R.drawable.ic_list_liquor_24
        ListIcon.PETS -> R.drawable.ic_list_pets_24
        ListIcon.GATE -> R.drawable.ic_list_gate_24
        ListIcon.MEDICATION -> R.drawable.ic_list_medication_24
        ListIcon.STUDY -> R.drawable.ic_list_study_24
        ListIcon.SNOWBOARDER -> R.drawable.ic_list_snowboarder_24
        ListIcon.HOME -> R.drawable.ic_list_home_24
        ListIcon.DUMBBELL -> R.drawable.ic_list_dumbbell_24
        ListIcon.CHILD_CARE -> R.drawable.ic_list_child_care_24
        ListIcon.GAMES -> R.drawable.ic_list_games_24
        ListIcon.PALETTE -> R.drawable.ic_list_palette_24
        ListIcon.APPAREL -> R.drawable.ic_list_apparel_24
        ListIcon.DIRECTIONS_CAR -> R.drawable.ic_list_directions_car_24
        ListIcon.LUGGAGE -> R.drawable.ic_list_luggage_24
        ListIcon.PET_SUPPLIES -> R.drawable.ic_list_pet_supplies_24
        ListIcon.SELF_CARE -> R.drawable.ic_list_self_care_24
        ListIcon.PHOTO_CAMERA -> R.drawable.ic_list_photo_camera_24
        ListIcon.BOOK -> R.drawable.ic_list_book_24
        ListIcon.SELF_IMPROVEMENT -> R.drawable.ic_list_self_improvement_24
        ListIcon.MOSAIC -> R.drawable.ic_list_mosaic_24
        ListIcon.LAPTOP -> R.drawable.ic_list_laptop_24
        ListIcon.STROLLER -> R.drawable.ic_list_stroller_24
        ListIcon.LIST_ALT -> R.drawable.ic_list_alt_24
    }
