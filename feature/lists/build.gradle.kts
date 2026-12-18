plugins {
    id("shoppinglist.android.feature")
}

android {
    namespace = "ru.practicum.android.shoppinglist.feature.lists"
}

dependencies {
    implementation(projects.core.database)
    implementation(projects.core.datastore)

    implementation(libs.androidx.room.runtime)
}
