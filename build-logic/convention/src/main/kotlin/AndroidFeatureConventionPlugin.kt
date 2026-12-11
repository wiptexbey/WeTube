import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("app.android.library.compose")
        pluginManager.apply("app.android.hilt")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        listOf(":core:ui", ":core:designsystem", ":core:data").forEach {
            dependencies.add("implementation", dependencies.project(mapOf("path" to it)))
        }
        dependencies.add("implementation", catalog.findLibrary("navigation-compose").get())
        dependencies.add("implementation", catalog.findLibrary("serialization-json").get())
        dependencies.add("implementation", catalog.findLibrary("hilt-navigation-compose").get())
    }
}
