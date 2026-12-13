plugins {
    id("shoppinglist.android.library.compose")
}

android {
    namespace = "ru.practicum.android.shoppinglist.core.designsystem"
}

dependencies {
    implementation(projects.core.model)
}
