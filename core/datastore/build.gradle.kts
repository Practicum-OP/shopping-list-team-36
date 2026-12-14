plugins {
    id("shoppinglist.android.library")
}

android {
    namespace = "ru.practicum.android.shoppinglist.core.datastore"
}

dependencies {
    api(projects.core.model)

    implementation(libs.androidx.datastore.preferences)
    api(libs.kotlinx.coroutines.android)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
}
