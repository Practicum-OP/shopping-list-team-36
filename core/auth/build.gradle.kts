plugins {
    id("shoppinglist.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "ru.practicum.android.shoppinglist.core.auth"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.model)

    api(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.retrofit.converter.kotlinx.serialization)
}
