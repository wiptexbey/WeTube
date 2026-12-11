import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

internal val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.versionInt(name: String): Int = catalog.findVersion(name).get().requiredVersion.toInt()

internal fun Project.configureAndroid(extension: CommonExtension) {
    extension.apply {
        namespace = providers.gradleProperty("app.namespace").get() + path.replace(':', '.')
        compileSdk {
            version = release(versionInt("compileSdk")) {
                minorApiLevel = versionInt("compileSdkMinor")
            }
        }
        defaultConfig.apply {
            minSdk = versionInt("minSdk")
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        compileOptions.apply {
            isCoreLibraryDesugaringEnabled = true
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
    dependencies.add("coreLibraryDesugaring", catalog.findLibrary("desugar-nio").get())
    // AGP supplies Kotlin support; do not apply org.jetbrains.kotlin.android.
    extensions.configure<KotlinAndroidProjectExtension> {
        jvmToolchain(versionInt("jdk"))
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            optIn.addAll("kotlinx.coroutines.ExperimentalCoroutinesApi", "androidx.media3.common.util.UnstableApi")
        }
    }
    listOf("junit", "coroutines-test", "turbine", "mockk").forEach {
        dependencies.add("testImplementation", catalog.findLibrary(it).get())
    }
    dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-test-junit").get())
    dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-test-runner").get())
}

internal fun Project.configureCompose(extension: CommonExtension) {
    pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    extension.buildFeatures.compose = true
    dependencies.add("implementation", dependencies.platform(catalog.findLibrary("compose-bom").get()))
    dependencies.add("androidTestImplementation", dependencies.platform(catalog.findLibrary("compose-bom").get()))
    listOf("compose-ui", "compose-foundation", "compose-ui-tooling-preview", "compose-material3", "lifecycle-runtime-compose", "lifecycle-viewmodel-compose").forEach {
        dependencies.add("implementation", catalog.findLibrary(it).get())
    }
    dependencies.add("debugImplementation", catalog.findLibrary("compose-ui-tooling").get())
    dependencies.add("debugImplementation", catalog.findLibrary("compose-ui-test-manifest").get())
    dependencies.add("androidTestImplementation", catalog.findLibrary("compose-ui-test-junit4").get())
}
