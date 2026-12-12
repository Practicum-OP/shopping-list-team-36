plugins {
    id("shoppinglist.android.feature")
}

android {
    namespace = "ru.practicum.android.shoppinglist.feature.onboarding"
}

dependencies {
    implementation(projects.core.datastore)
}
