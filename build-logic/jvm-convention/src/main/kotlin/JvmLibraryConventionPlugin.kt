import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(libs.findVersion("jdk").get().requiredVersion.toInt())
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_17)
                optIn.addAll("kotlinx.coroutines.ExperimentalCoroutinesApi")
            }
        }
        listOf("junit", "coroutines-test", "turbine", "mockk").forEach {
            dependencies.add("testImplementation", libs.findLibrary(it).get())
        }
    }
}
