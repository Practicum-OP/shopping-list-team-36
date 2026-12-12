import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import ru.practicum.android.shoppinglist.buildlogic.libs
import ru.practicum.android.shoppinglist.buildlogic.library

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("shoppinglist.android.library.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:model"))
            add("implementation", project(":core:common"))

            add("implementation", platform(libs.library("koin-bom")))
            add("implementation", libs.library("koin-android"))
            add("implementation", libs.library("koin-androidx-compose"))

            add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.library("androidx-navigation-compose"))
            add("implementation", libs.library("kotlinx-serialization-json"))
            add("implementation", libs.library("kotlinx-coroutines-android"))
        }
    }
}
