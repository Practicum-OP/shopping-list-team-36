import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import ru.practicum.android.shoppinglist.buildlogic.configureDetekt
import ru.practicum.android.shoppinglist.buildlogic.configureAndroidCompose
import ru.practicum.android.shoppinglist.buildlogic.configureKotlinAndroid
import ru.practicum.android.shoppinglist.buildlogic.configureUnitTests
import ru.practicum.android.shoppinglist.buildlogic.libs
import ru.practicum.android.shoppinglist.buildlogic.version

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.android")

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            configureAndroidCompose(this)
            defaultConfig.targetSdk = libs.version("targetSdk")
        }
        configureUnitTests()
        configureDetekt()
    }
}
