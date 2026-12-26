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

    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
