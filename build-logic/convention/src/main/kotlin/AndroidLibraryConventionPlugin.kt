import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import ru.practicum.android.shoppinglist.buildlogic.configureDetekt
import ru.practicum.android.shoppinglist.buildlogic.configureKotlinAndroid
import ru.practicum.android.shoppinglist.buildlogic.configureUnitTests
import ru.practicum.android.shoppinglist.buildlogic.libs
import ru.practicum.android.shoppinglist.buildlogic.version

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        pluginManager.apply("org.jetbrains.kotlin.android")

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            if (file("consumer-rules.pro").exists()) {
                defaultConfig.consumerProguardFiles("consumer-rules.pro")
            }
            testOptions.targetSdk = libs.version("targetSdk")
            lint.targetSdk = libs.version("targetSdk")
        }
        configureUnitTests()
        configureDetekt()
    }
}
