plugins {
    id("shoppinglist.android.library")
}

android {
    namespace = "ru.practicum.android.shoppinglist.core.common"
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
}
