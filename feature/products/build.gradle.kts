plugins {
    id("shoppinglist.android.feature")
}

android {
    namespace = "ru.practicum.android.shoppinglist.feature.products"
}

dependencies {
    implementation(projects.core.database)
    implementation(libs.androidx.room.runtime)
    implementation(libs.reorderable)
}
