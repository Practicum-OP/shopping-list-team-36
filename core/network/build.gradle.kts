plugins {
    id("shoppinglist.android.library")
}

android {
    namespace = "ru.practicum.android.shoppinglist.core.network"
}

dependencies {
    implementation(projects.core.auth)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(libs.okhttp.mockwebserver)
}
