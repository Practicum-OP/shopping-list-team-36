plugins {
    id("shoppinglist.android.feature")
}

android {
    namespace = "ru.practicum.android.shoppinglist.feature.auth"
}

dependencies {
    implementation(projects.core.auth)
    implementation(libs.retrofit)
}
