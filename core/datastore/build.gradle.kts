plugins {
    id("shoppinglist.android.library")
}

android {
    namespace = "ru.practicum.android.shoppinglist.core.datastore"
}

dependencies {
    implementation(projects.core.model)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
}
