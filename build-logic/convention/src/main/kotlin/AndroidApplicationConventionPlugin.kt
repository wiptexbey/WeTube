import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        extensions.configure<ApplicationExtension> {
            configureAndroid(this)
            namespace = providers.gradleProperty("app.namespace").get()
            defaultConfig {
                applicationId = namespace
                targetSdk = versionInt("targetSdk")
                versionCode = versionInt("appVersionCode")
                versionName = catalog.findVersion("appVersion").get().requiredVersion
            }
            buildFeatures.buildConfig = true
            buildTypes {
                getByName("debug") { applicationIdSuffix = ".debug" }
                getByName("release") {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                }
            }
            splits {
                abi {
                    isEnable = true
                    reset()
                    include("arm64-v8a", "armeabi-v7a", "x86_64")
                    isUniversalApk = true
                }
            }
            dependenciesInfo {
                includeInApk = false
                includeInBundle = false
            }
        }
    }
}
