import androidx.room.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("androidx.room")
        extensions.configure<RoomExtension> { schemaDirectory(layout.projectDirectory.dir("schemas").asFile.path) }
        dependencies.add("implementation", catalog.findLibrary("room-runtime").get())
        dependencies.add("implementation", catalog.findLibrary("room-ktx").get())
        dependencies.add("ksp", catalog.findLibrary("room-compiler").get())
    }
}
