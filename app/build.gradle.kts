plugins {
    id("shoppinglist.android.application")
}

android {
    namespace = "ru.practicum.android.shoppinglist"

    defaultConfig {
        applicationId = "ru.practicum.android.shoppinglist"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.lists)
    implementation(projects.feature.products)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.espresso.core)
}
