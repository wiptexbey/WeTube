> Arşiv: Bu dosya ilk iskelet teslimini anlatır. Güncel durum README.md ve docs/RELEASE.md içindedir.

# Tam kaynak teslimi

## 1. Dosya ağacı

```text
root/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── kotlin/
│   │       │   └── dev/
│   │       │       └── PLACEHOLDER/
│   │       │           └── app/
│   │       │               ├── navigation/
│   │       │               │   └── AppNavHost.kt
│   │       │               ├── MainActivity.kt
│   │       │               └── PlaceholderApplication.kt
│   │       ├── res/
│   │       │   └── values/
│   │       │       ├── strings.xml
│   │       │       └── themes.xml
│   │       └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── build-logic/
│   ├── convention/
│   │   ├── src/
│   │   │   └── main/
│   │   │       └── kotlin/
│   │   │           ├── AndroidApplicationComposeConventionPlugin.kt
│   │   │           ├── AndroidApplicationConventionPlugin.kt
│   │   │           ├── AndroidConfiguration.kt
│   │   │           ├── AndroidFeatureConventionPlugin.kt
│   │   │           ├── AndroidHiltConventionPlugin.kt
│   │   │           ├── AndroidLibraryComposeConventionPlugin.kt
│   │   │           ├── AndroidLibraryConventionPlugin.kt
│   │   │           └── AndroidRoomConventionPlugin.kt
│   │   └── build.gradle.kts
│   ├── jvm-convention/
│   │   ├── src/
│   │   │   └── main/
│   │   │       └── kotlin/
│   │   │           └── JvmLibraryConventionPlugin.kt
│   │   └── build.gradle.kts
│   ├── gradle.properties
│   └── settings.gradle.kts
├── core/
│   ├── auth/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── auth/
│   │   │       │                   ├── cookie/
│   │   │       │                   │   └── CookieExtractor.kt
│   │   │       │                   ├── session/
│   │   │       │                   │   ├── AuthState.kt
│   │   │       │                   │   └── SessionManager.kt
│   │   │       │                   └── webview/
│   │   │       │                       └── LoginWebView.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── common/
│   │   ├── src/
│   │   │   └── main/
│   │   │       └── kotlin/
│   │   │           └── dev/
│   │   │               └── PLACEHOLDER/
│   │   │                   └── app/
│   │   │                       └── common/
│   │   │                           ├── extensions/
│   │   │                           │   └── Extensions.kt
│   │   │                           ├── AppResult.kt
│   │   │                           └── DispatcherProvider.kt
│   │   └── build.gradle.kts
│   ├── data/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── data/
│   │   │       │                   └── repository/
│   │   │       │                       └── MusicRepository.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── database/
│   │   ├── schemas/
│   │   │   └── .gitkeep
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── database/
│   │   │       │                   └── LibraryDatabase.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── datastore/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── datastore/
│   │   │       │                   └── EncryptedDataStoreProvider.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── designsystem/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── designsystem/
│   │   │       │                   ├── component/
│   │   │       │                   │   └── Components.kt
│   │   │       │                   └── theme/
│   │   │       │                       ├── AppTheme.kt
│   │   │       │                       ├── Color.kt
│   │   │       │                       └── Type.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── innertube/
│   │   ├── src/
│   │   │   └── main/
│   │   │       └── kotlin/
│   │   │           └── dev/
│   │   │               └── PLACEHOLDER/
│   │   │                   └── app/
│   │   │                       └── innertube/
│   │   │                           ├── auth/
│   │   │                           │   └── SapisidHashAuthorization.kt
│   │   │                           ├── cipher/
│   │   │                           │   └── StreamCipher.kt
│   │   │                           ├── client/
│   │   │                           │   ├── ClientContext.kt
│   │   │                           │   └── InnerTubeClient.kt
│   │   │                           ├── endpoint/
│   │   │                           │   ├── BrowseEndpoint.kt
│   │   │                           │   ├── GetQueueEndpoint.kt
│   │   │                           │   ├── NextEndpoint.kt
│   │   │                           │   ├── PlayerEndpoint.kt
│   │   │                           │   └── SearchEndpoint.kt
│   │   │                           ├── parser/
│   │   │                           │   └── ResponseParser.kt
│   │   │                           ├── request/
│   │   │                           │   ├── BrowseRequest.kt
│   │   │                           │   ├── GetQueueRequest.kt
│   │   │                           │   ├── NextRequest.kt
│   │   │                           │   ├── PlayerRequest.kt
│   │   │                           │   └── SearchRequest.kt
│   │   │                           └── response/
│   │   │                               ├── BrowseResponse.kt
│   │   │                               ├── GetQueueResponse.kt
│   │   │                               ├── NextResponse.kt
│   │   │                               ├── PlayerResponse.kt
│   │   │                               └── SearchResponse.kt
│   │   └── build.gradle.kts
│   ├── media/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── media/
│   │   │       │                   ├── cache/
│   │   │       │                   │   └── SimpleCacheProvider.kt
│   │   │       │                   ├── datasource/
│   │   │       │                   │   └── ResolvingDataSourceFactory.kt
│   │   │       │                   ├── player/
│   │   │       │                   │   └── ExoPlayerFactory.kt
│   │   │       │                   └── service/
│   │   │       │                       └── PlaybackService.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── model/
│   │   ├── src/
│   │   │   └── main/
│   │   │       └── kotlin/
│   │   │           └── dev/
│   │   │               └── PLACEHOLDER/
│   │   │                   └── app/
│   │   │                       └── model/
│   │   │                           ├── Album.kt
│   │   │                           ├── Artist.kt
│   │   │                           ├── Playlist.kt
│   │   │                           └── Song.kt
│   │   └── build.gradle.kts
│   ├── network/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── network/
│   │   │       │                   ├── di/
│   │   │       │                   │   └── NetworkModule.kt
│   │   │       │                   └── HttpClientProvider.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   └── ui/
│       ├── src/
│       │   └── main/
│       │       ├── kotlin/
│       │       │   └── dev/
│       │       │       └── PLACEHOLDER/
│       │       │           └── app/
│       │       │               └── ui/
│       │       │                   └── component/
│       │       │                       ├── AlbumCard.kt
│       │       │                       └── SongRow.kt
│       │       └── AndroidManifest.xml
│       └── build.gradle.kts
├── docs/
│   ├── superpowers/
│   │   ├── plans/
│   │   │   └── 2026-11-01-scaffold.md
│   │   └── specs/
│   │       └── 2026-11-01-scaffold-design.md
│   ├── verification.md
│   └── versions.md
├── feature/
│   ├── auth/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── feature/
│   │   │       │                   └── auth/
│   │   │       │                       ├── navigation/
│   │   │       │                       │   └── AuthRoute.kt
│   │   │       │                       ├── ui/
│   │   │       │                       │   └── AuthScreen.kt
│   │   │       │                       └── AuthViewModel.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── home/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── feature/
│   │   │       │                   └── home/
│   │   │       │                       ├── navigation/
│   │   │       │                       │   └── HomeRoute.kt
│   │   │       │                       ├── ui/
│   │   │       │                       │   └── HomeScreen.kt
│   │   │       │                       └── HomeViewModel.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── library/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── feature/
│   │   │       │                   └── library/
│   │   │       │                       ├── navigation/
│   │   │       │                       │   └── LibraryRoute.kt
│   │   │       │                       ├── ui/
│   │   │       │                       │   └── LibraryScreen.kt
│   │   │       │                       └── LibraryViewModel.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── player/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── feature/
│   │   │       │                   └── player/
│   │   │       │                       ├── navigation/
│   │   │       │                       │   └── PlayerRoute.kt
│   │   │       │                       ├── ui/
│   │   │       │                       │   └── PlayerScreen.kt
│   │   │       │                       └── PlayerViewModel.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   ├── search/
│   │   ├── src/
│   │   │   └── main/
│   │   │       ├── kotlin/
│   │   │       │   └── dev/
│   │   │       │       └── PLACEHOLDER/
│   │   │       │           └── app/
│   │   │       │               └── feature/
│   │   │       │                   └── search/
│   │   │       │                       ├── navigation/
│   │   │       │                       │   └── SearchRoute.kt
│   │   │       │                       ├── ui/
│   │   │       │                       │   └── SearchScreen.kt
│   │   │       │                       └── SearchViewModel.kt
│   │   │       └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   └── settings/
│       ├── src/
│       │   └── main/
│       │       ├── kotlin/
│       │       │   └── dev/
│       │       │       └── PLACEHOLDER/
│       │       │           └── app/
│       │       │               └── feature/
│       │       │                   └── settings/
│       │       │                       ├── navigation/
│       │       │                       │   └── SettingsRoute.kt
│       │       │                       ├── ui/
│       │       │                       │   └── SettingsScreen.kt
│       │       │                       └── SettingsViewModel.kt
│       │       └── AndroidManifest.xml
│       └── build.gradle.kts
├── gradle/
│   ├── wrapper/
│   │   ├── gradle-wrapper.jar
│   │   └── gradle-wrapper.properties
│   └── libs.versions.toml
├── LICENSES/
│   └── Apache-2.0.txt
├── .editorconfig
├── .gitattributes
├── .gitignore
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── LICENSE
├── README.md
├── settings.gradle.kts
└── THIRD_PARTY_NOTICES.md
```

Bu ağaç proje kaynaklarının tamamını içerir. Üretilmiş build/cache dosyaları, indirilen geçici araçlar ve bu teslim belgesinin kendisi kaynak ağacına dahil değildir.

## 2. Dosyaların eksiksiz içerikleri

### `.editorconfig`

```text
root = true

[*]
charset = utf-8
end_of_line = lf
insert_final_newline = true
indent_style = space
indent_size = 4
trim_trailing_whitespace = true

[*.{kt,kts}]
ktlint_code_style = android_studio
ktlint_function_naming_ignore_when_annotated_with = Composable
ij_kotlin_allow_trailing_comma = true
ij_kotlin_allow_trailing_comma_on_call_site = true

# The requested root package intentionally contains an uppercase placeholder.
# Comment-only files reserve packages without adding implementation code.
[**/src/**/*.kt]
ktlint_standard_package-name = disabled
ktlint_standard_no-empty-file = disabled

[*.{xml,toml,md}]
indent_size = 4

[gradlew.bat]
end_of_line = crlf
```

### `.gitattributes`

```text
* text=auto
*.kt text eol=lf
*.kts text eol=lf
*.toml text eol=lf
*.xml text eol=lf
*.md text eol=lf
gradlew text eol=lf
gradlew.bat text eol=crlf
*.jar binary
```

### `.gitignore`

```text
.gradle/
.kotlin/
**/build/
.idea/
*.iml
local.properties
captures/
.externalNativeBuild/
.cxx/
*.jks
*.keystore
.DS_Store
Thumbs.db
.scaffold/
```

### `app/build.gradle.kts`

```kotlin
plugins {
    id("app.android.application.compose")
    id("app.android.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    implementation(projects.feature.home)
    implementation(projects.feature.search)
    implementation(projects.feature.library)
    implementation(projects.feature.player)
    implementation(projects.feature.auth)
    implementation(projects.feature.settings)
    implementation(projects.core.designsystem)
    implementation(projects.core.media)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.serialization.json)
    implementation(libs.profileinstaller)
}
```

### `app/proguard-rules.pro`

```text
# Libraries ship their consumer rules. Keep only metadata required by this scaffold.
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

# Ktor engines discovered through service metadata.
-keep class io.ktor.client.engine.okhttp.OkHttpEngineContainer { *; }

# Serialization's generated serializers and companion lookup.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> { static <1>$Companion Companion; }
-keepclassmembers class **$$serializer { *; }

# The manifest roots the media service; Media3 supplies its own consumer rules.
# Room generates and loads database implementations when entities are added.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class **_Impl { *; }
```

### `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <application
        android:name="dev.PLACEHOLDER.app.PlaceholderApplication"
        android:allowBackup="false"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Placeholder">
        <activity android:name="dev.PLACEHOLDER.app.MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### `app/src/main/kotlin/dev/PLACEHOLDER/app/MainActivity.kt`

```kotlin
package dev.PLACEHOLDER.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.PLACEHOLDER.app.designsystem.theme.AppTheme
import dev.PLACEHOLDER.app.navigation.AppNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme { AppNavHost() }
        }
    }
}
```

### `app/src/main/kotlin/dev/PLACEHOLDER/app/navigation/AppNavHost.kt`

```kotlin
package dev.PLACEHOLDER.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable

@Serializable
private data object PlaceholderRoute

@Composable
fun AppNavHost() {
    NavHost(navController = rememberNavController(), startDestination = PlaceholderRoute) {
        composable<PlaceholderRoute> {
            // Intentionally empty until feature navigation is implemented.
        }
    }
}
```

### `app/src/main/kotlin/dev/PLACEHOLDER/app/PlaceholderApplication.kt`

```kotlin
package dev.PLACEHOLDER.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PlaceholderApplication : Application()
```

### `app/src/main/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name" translatable="false">PLACEHOLDER_APP_NAME</string>
</resources>
```

### `app/src/main/res/values/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Placeholder" parent="android:style/Theme.Material.Light.NoActionBar">
        <item name="android:fontFamily">sans</item>
        <item name="android:windowLightStatusBar">true</item>
        <item name="android:windowActionModeOverlay">true</item>
        <item name="android:windowBackground">@android:color/transparent</item>
    </style>
</resources>
```

### `build-logic/convention/build.gradle.kts`

```kotlin
plugins {
    `kotlin-dsl`
}
kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}
dependencies {
    implementation(libs.android.gradlePlugin)
    implementation(libs.kotlin.gradlePlugin)
    implementation(libs.kotlin.compose.gradlePlugin)
    implementation(libs.kotlin.serialization.gradlePlugin)
    implementation(libs.ksp.gradlePlugin)
    implementation(libs.hilt.gradlePlugin)
    implementation(libs.room.gradlePlugin)
}
gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "app.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidApplicationCompose") {
            id = "app.android.application.compose"
            implementationClass = "AndroidApplicationComposeConventionPlugin"
        }
        register("androidLibrary") {
            id = "app.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "app.android.library.compose"
            implementationClass = "AndroidLibraryComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "app.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("androidHilt") {
            id = "app.android.hilt"
            implementationClass = "AndroidHiltConventionPlugin"
        }
        register("androidRoom") {
            id = "app.android.room"
            implementationClass = "AndroidRoomConventionPlugin"
        }
    }
}
```

### `build-logic/convention/src/main/kotlin/AndroidApplicationComposeConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("app.android.application")
        extensions.configure<ApplicationExtension> { configureCompose(this) }
    }
}
```

### `build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt`

```kotlin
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
```

### `build-logic/convention/src/main/kotlin/AndroidConfiguration.kt`

```kotlin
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
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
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
    listOf("compose-ui", "compose-ui-tooling-preview", "compose-material3", "lifecycle-runtime-compose", "lifecycle-viewmodel-compose").forEach {
        dependencies.add("implementation", catalog.findLibrary(it).get())
    }
    dependencies.add("debugImplementation", catalog.findLibrary("compose-ui-tooling").get())
    dependencies.add("debugImplementation", catalog.findLibrary("compose-ui-test-manifest").get())
    dependencies.add("androidTestImplementation", catalog.findLibrary("compose-ui-test-junit4").get())
}
```

### `build-logic/convention/src/main/kotlin/AndroidFeatureConventionPlugin.kt`

```kotlin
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
```

### `build-logic/convention/src/main/kotlin/AndroidHiltConventionPlugin.kt`

```kotlin
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidHiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")
        dependencies.add("implementation", catalog.findLibrary("hilt-android").get())
        dependencies.add("ksp", catalog.findLibrary("hilt-compiler").get())
    }
}
```

### `build-logic/convention/src/main/kotlin/AndroidLibraryComposeConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("app.android.library")
        extensions.configure<LibraryExtension> { configureCompose(this) }
    }
}
```

### `build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> { configureAndroid(this) }
    }
}
```

### `build-logic/convention/src/main/kotlin/AndroidRoomConventionPlugin.kt`

```kotlin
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
```

### `build-logic/gradle.properties`

```properties
org.gradle.configuration-cache=true
org.gradle.caching=true
kotlin.code.style=official
```

### `build-logic/jvm-convention/build.gradle.kts`

```kotlin
plugins {
    `kotlin-dsl`
}
kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}
dependencies {
    implementation(libs.kotlin.gradlePlugin)
    implementation(libs.kotlin.serialization.gradlePlugin)
}
gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "app.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
    }
}
```

### `build-logic/jvm-convention/src/main/kotlin/JvmLibraryConventionPlugin.kt`

```kotlin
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
```

### `build-logic/settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
rootProject.name = "build-logic"
include(":jvm-convention")
val outer = gradle.parent
val jvmOnly = outer?.extra?.properties?.get("scaffoldJvmOnly") as? Boolean
    ?: providers.gradleProperty("jvmOnly").map(String::toBoolean).getOrElse(false)
if (!jvmOnly) include(":convention")
```

### `build.gradle.kts`

```kotlin
import org.jlleitschuh.gradle.ktlint.KtlintExtension

buildscript {
    // KGP and AGP must share the parent classloader for built-in Kotlin.
    // Keep the Android artifact out of explicitly scoped JVM-only builds.
    if (gradle.extra["scaffoldJvmOnly"] != true) {
        dependencies {
            classpath(libs.android.gradlePlugin)
        }
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ktlint)
}

val ktlintVersion = libs.versions.ktlint.get()
allprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    extensions.configure<KtlintExtension> {
        version.set(ktlintVersion)
        android.set(true)
        filter {
            exclude("**/build/**", "**/.scaffold/**", "**/.gradle/**")
        }
    }
}

tasks.wrapper {
    gradleVersion = libs.versions.gradle.get()
    distributionType = Wrapper.DistributionType.BIN
}
```

### `core/auth/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library.compose")
    id("app.android.hilt")
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.datastore)
    implementation(libs.webkit)
    implementation(libs.coroutines.android)
}
```

### `core/auth/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/auth/src/main/kotlin/dev/PLACEHOLDER/app/auth/cookie/CookieExtractor.kt`

```kotlin
package dev.PLACEHOLDER.app.auth.cookie

interface CookieExtractor {
    // TODO: Read cookies through the platform CookieManager.
    fun extract(origin: String): String?
}
```

### `core/auth/src/main/kotlin/dev/PLACEHOLDER/app/auth/session/AuthState.kt`

```kotlin
package dev.PLACEHOLDER.app.auth.session

sealed interface AuthState {
    data object LoggedOut : AuthState
    data object LoggedIn : AuthState
    data object Expired : AuthState
}
```

### `core/auth/src/main/kotlin/dev/PLACEHOLDER/app/auth/session/SessionManager.kt`

```kotlin
package dev.PLACEHOLDER.app.auth.session

import kotlinx.coroutines.flow.StateFlow

interface SessionManager {
    val state: StateFlow<AuthState>
}
```

### `core/auth/src/main/kotlin/dev/PLACEHOLDER/app/auth/webview/LoginWebView.kt`

```kotlin
package dev.PLACEHOLDER.app.auth.webview

import androidx.compose.runtime.Composable

@Composable
fun LoginWebView() {
    // TODO: Add the login WebView in a later implementation.
}
```

### `core/common/build.gradle.kts`

```kotlin
plugins {
    id("app.jvm.library")
}

dependencies {
    implementation(libs.coroutines.core)
}
```

### `core/common/src/main/kotlin/dev/PLACEHOLDER/app/common/AppResult.kt`

```kotlin
package dev.PLACEHOLDER.app.common

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError
```

### `core/common/src/main/kotlin/dev/PLACEHOLDER/app/common/DispatcherProvider.kt`

```kotlin
package dev.PLACEHOLDER.app.common

import kotlinx.coroutines.CoroutineDispatcher

interface DispatcherProvider {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}
```

### `core/common/src/main/kotlin/dev/PLACEHOLDER/app/common/extensions/Extensions.kt`

```kotlin
package dev.PLACEHOLDER.app.common.extensions

// TODO: Add common extensions when their contracts are defined.
```

### `core/data/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library")
    id("app.android.hilt")
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.innertube)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.auth)
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.coroutines.android)
}
```

### `core/data/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/data/src/main/kotlin/dev/PLACEHOLDER/app/data/repository/MusicRepository.kt`

```kotlin
package dev.PLACEHOLDER.app.data.repository

interface MusicRepository
```

### `core/database/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library")
    id("app.android.hilt")
    id("app.android.room")
}

dependencies {
    implementation(projects.core.model)
}
```

### `core/database/schemas/.gitkeep`

```text
```

### `core/database/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/database/src/main/kotlin/dev/PLACEHOLDER/app/database/LibraryDatabase.kt`

```kotlin
package dev.PLACEHOLDER.app.database

// TODO: Define Room entities and DAOs before adding an annotated database.
class LibraryDatabase
```

### `core/datastore/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library")
    id("app.android.hilt")
}

dependencies {
    implementation(projects.core.common)
    implementation(libs.datastore.core)
    implementation(libs.tink.android)
    implementation(libs.serialization.json)
}
```

### `core/datastore/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/datastore/src/main/kotlin/dev/PLACEHOLDER/app/datastore/EncryptedDataStoreProvider.kt`

```kotlin
package dev.PLACEHOLDER.app.datastore

interface EncryptedDataStoreProvider {
    // TODO: Define DataStore serializers backed by Tink AEAD.
}
```

### `core/designsystem/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library.compose")
}

dependencies {
    implementation(libs.compose.icons.extended)
}
```

### `core/designsystem/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/designsystem/src/main/kotlin/dev/PLACEHOLDER/app/designsystem/component/Components.kt`

```kotlin
package dev.PLACEHOLDER.app.designsystem.component

// TODO: Add shared design components.
```

### `core/designsystem/src/main/kotlin/dev/PLACEHOLDER/app/designsystem/theme/AppTheme.kt`

```kotlin
package dev.PLACEHOLDER.app.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}
```

### `core/designsystem/src/main/kotlin/dev/PLACEHOLDER/app/designsystem/theme/Color.kt`

```kotlin
package dev.PLACEHOLDER.app.designsystem.theme

// TODO: Define the color system.
```

### `core/designsystem/src/main/kotlin/dev/PLACEHOLDER/app/designsystem/theme/Type.kt`

```kotlin
package dev.PLACEHOLDER.app.designsystem.theme

// TODO: Define typography.
```

### `core/innertube/build.gradle.kts`

```kotlin
plugins {
    id("app.jvm.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    implementation(projects.core.common)
    implementation(libs.ktor.client.core)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.core)
}
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/auth/SapisidHashAuthorization.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.auth

interface SapisidHashAuthorization {
    // TODO: Derive the authorization header from a cookie, origin and timestamp.
    fun create(cookie: String, origin: String, epochSeconds: Long): String
}
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/cipher/StreamCipher.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.cipher

// TODO: Reserve stream signature and n-parameter resolution; no JS engine.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/client/ClientContext.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.client

import kotlinx.serialization.Serializable

@Serializable
data class ClientContext(
    val clientName: String,
    val clientVersion: String,
    val hl: String,
    val gl: String,
)
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/client/InnerTubeClient.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.client

interface InnerTubeClient

class DefaultInnerTubeClient : InnerTubeClient
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/endpoint/BrowseEndpoint.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.endpoint

// TODO: Define the browse endpoint contract; no host or requests yet.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/endpoint/GetQueueEndpoint.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.endpoint

// TODO: Define the music/get_queue endpoint contract; no host or requests yet.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/endpoint/NextEndpoint.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.endpoint

// TODO: Define the next endpoint contract; no host or requests yet.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/endpoint/PlayerEndpoint.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.endpoint

// TODO: Define the player endpoint contract; no host or requests yet.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/endpoint/SearchEndpoint.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.endpoint

// TODO: Define the search endpoint contract; no host or requests yet.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/parser/ResponseParser.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.parser

// TODO: Define parsers without introducing domain-model dependencies here.
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/request/BrowseRequest.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.request

import kotlinx.serialization.Serializable

@Serializable
class BrowseRequest
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/request/GetQueueRequest.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.request

import kotlinx.serialization.Serializable

@Serializable
class GetQueueRequest
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/request/NextRequest.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.request

import kotlinx.serialization.Serializable

@Serializable
class NextRequest
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/request/PlayerRequest.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.request

import kotlinx.serialization.Serializable

@Serializable
class PlayerRequest
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/request/SearchRequest.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.request

import kotlinx.serialization.Serializable

@Serializable
class SearchRequest
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/response/BrowseResponse.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.response

import kotlinx.serialization.Serializable

@Serializable
class BrowseResponse
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/response/GetQueueResponse.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.response

import kotlinx.serialization.Serializable

@Serializable
class GetQueueResponse
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/response/NextResponse.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.response

import kotlinx.serialization.Serializable

@Serializable
class NextResponse
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/response/PlayerResponse.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.response

import kotlinx.serialization.Serializable

@Serializable
class PlayerResponse
```

### `core/innertube/src/main/kotlin/dev/PLACEHOLDER/app/innertube/response/SearchResponse.kt`

```kotlin
package dev.PLACEHOLDER.app.innertube.response

import kotlinx.serialization.Serializable

@Serializable
class SearchResponse
```

### `core/media/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library")
    id("app.android.hilt")
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.datasource.okhttp)
    implementation(platform(libs.okhttp.bom))
}
```

### `core/media/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application>
        <service
            android:name="dev.PLACEHOLDER.app.media.service.PlaybackService"
            android:exported="true"
            android:foregroundServiceType="mediaPlayback">
            <intent-filter>
                <action android:name="androidx.media3.session.MediaSessionService" />
            </intent-filter>
        </service>
    </application>
</manifest>
```

### `core/media/src/main/kotlin/dev/PLACEHOLDER/app/media/cache/SimpleCacheProvider.kt`

```kotlin
package dev.PLACEHOLDER.app.media.cache

import androidx.media3.datasource.cache.SimpleCache

interface SimpleCacheProvider {
    fun get(): SimpleCache
}
```

### `core/media/src/main/kotlin/dev/PLACEHOLDER/app/media/datasource/ResolvingDataSourceFactory.kt`

```kotlin
package dev.PLACEHOLDER.app.media.datasource

import androidx.media3.datasource.ResolvingDataSource

interface ResolvingDataSourceFactory {
    fun create(): ResolvingDataSource.Factory
}
```

### `core/media/src/main/kotlin/dev/PLACEHOLDER/app/media/player/ExoPlayerFactory.kt`

```kotlin
package dev.PLACEHOLDER.app.media.player

import android.content.Context
import androidx.media3.exoplayer.ExoPlayer

interface ExoPlayerFactory {
    fun create(context: Context): ExoPlayer
}
```

### `core/media/src/main/kotlin/dev/PLACEHOLDER/app/media/service/PlaybackService.kt`

```kotlin
package dev.PLACEHOLDER.app.media.service

import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = null
}
```

### `core/model/build.gradle.kts`

```kotlin
plugins {
    id("app.jvm.library")
}
```

### `core/model/src/main/kotlin/dev/PLACEHOLDER/app/model/Album.kt`

```kotlin
package dev.PLACEHOLDER.app.model

class Album
```

### `core/model/src/main/kotlin/dev/PLACEHOLDER/app/model/Artist.kt`

```kotlin
package dev.PLACEHOLDER.app.model

class Artist
```

### `core/model/src/main/kotlin/dev/PLACEHOLDER/app/model/Playlist.kt`

```kotlin
package dev.PLACEHOLDER.app.model

class Playlist
```

### `core/model/src/main/kotlin/dev/PLACEHOLDER/app/model/Song.kt`

```kotlin
package dev.PLACEHOLDER.app.model

class Song
```

### `core/network/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library")
    id("app.android.hilt")
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.innertube)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.contentNegotiation)
    implementation(libs.ktor.serialization.json)
    implementation(libs.ktor.client.encoding)
    debugImplementation(libs.ktor.client.logging)
    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)
    implementation(libs.okhttp.brotli)
}
```

### `core/network/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/network/src/main/kotlin/dev/PLACEHOLDER/app/network/di/NetworkModule.kt`

```kotlin
package dev.PLACEHOLDER.app.network.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    // TODO: Bind InnerTube and configure cookies/headers here.
}
```

### `core/network/src/main/kotlin/dev/PLACEHOLDER/app/network/HttpClientProvider.kt`

```kotlin
package dev.PLACEHOLDER.app.network

import io.ktor.client.HttpClient

interface HttpClientProvider {
    fun create(): HttpClient
}
```

### `core/ui/build.gradle.kts`

```kotlin
plugins {
    id("app.android.library.compose")
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(platform(libs.okhttp.bom))
}
```

### `core/ui/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `core/ui/src/main/kotlin/dev/PLACEHOLDER/app/ui/component/AlbumCard.kt`

```kotlin
package dev.PLACEHOLDER.app.ui.component

import androidx.compose.runtime.Composable

@Composable
fun AlbumCard() {
    // TODO: Implement the shared component.
}
```

### `core/ui/src/main/kotlin/dev/PLACEHOLDER/app/ui/component/SongRow.kt`

```kotlin
package dev.PLACEHOLDER.app.ui.component

import androidx.compose.runtime.Composable

@Composable
fun SongRow() {
    // TODO: Implement the shared component.
}
```

### `docs/superpowers/plans/2026-11-01-scaffold.md`

```markdown
# Android Scaffold Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Create the requested GPL-3.0 native Android skeleton without business logic.

**Architecture:** Compiled convention plugins centralize Android, Compose, Hilt,
Room and JVM configuration. JVM-scoped tasks select JVM-only projects, so the
InnerTube build does not configure Android modules.

**Tech Stack:** Kotlin, Gradle Kotlin DSL, AGP built-in Kotlin, KSP2, Compose,
Hilt, Ktor, Room, Media3. All versions are catalog-managed.

**Spec:** ../specs/2026-11-01-scaffold-design.md

## Global Constraints

- JDK 17; minSdk 26; current stable compileSdk/targetSdk.
- No app logic, network calls, XML layouts, Java sources, kapt or trackers.
- Feature-to-feature dependencies and Android dependencies in JVM modules forbidden.
- Preserve the approved naming exceptions; no com.google.android.gms dependencies.
- Do not claim a build passed without an actual successful build.

## Review Focus

- SDK-free JVM invocation must exclude Android configuration and Android plugins.
- AGP built-in Kotlin must not apply the legacy Android Kotlin plugin.
- KSP/Hilt/Room plugin classpaths and processors must use the same catalog.
- Blank navigation must have a valid typed start destination.
- Manifest service/permissions, release shrinking and ABI distribution must exist.

## Task 1: Build infrastructure

Files: root Gradle files, gradle/libs.versions.toml, build-logic/settings.gradle.kts,
build-logic/convention and build-logic/jvm-convention.

- [x] Resolve official metadata, record source links and VERIFY exceptions.
- [x] Create wrapper, repositories, catalog and eight convention plugin IDs.
- [x] Verify catalog parsing, module inclusion and JVM-only settings selection.

## Task 2: Module placeholders

Files: app, core/* and feature/* Kotlin/manifest/build files.

- [x] Create the requested package structure and signatures, without app logic.
- [x] Add dependency edges and required dependency declarations.
- [x] Check graph cycles, JVM boundaries, feature isolation and XML parsing.

## Task 3: Verification and delivery

Files: LICENSE, README.md, docs/versions.md, docs/verification.md, DELIVERY.md.

- [x] Verify wrapper integrity and execute scoped JVM and Android build commands.
- [x] Report actual results and installation instructions; no inferred success.
- [x] Produce a full tree and complete file contents in the delivery document.

## Execution record

Ruling: Direct execution and no further questions were explicitly requested.
Ruling: This is configuration and placeholders; verify actual build integration
rather than adding implementation-mirroring unit tests to empty app classes.
Ruling: Empty directory has no Git checkout; work directly in the authorized root.

Task 1: complete. Wrapper checksum verified; all 48 versioned library POMs exist.
Task 2: complete. 18 product modules, 84 source/resource files; structural check
PASS, 17 XML files parse, no cycles or feature-to-feature edges.
Task 3: complete. Final assembleDebug PASS (3s, configuration cache reused), final
SDK-free :core:innertube:build PASS (19s); all-module ktlintFormat PASS (50s).
No unit-test behavior assertions: all test source sets are intentionally empty.
Final review: independent read-only reviewer found no important structural issue;
the explicit jvmOnly override wording was corrected. Actual API/classloader issues
found by compilation were fixed and both required build commands rerun to green.
See docs/verification.md for decisions, remaining SDK VERIFY markers and exclusions.
```

### `docs/superpowers/specs/2026-11-01-scaffold-design.md`

```markdown
# Native Android scaffold

Approved scope: build configuration and empty Kotlin placeholders only. No network
requests, playback, encryption, authentication implementation, or product screens.

Use the requested app, eleven core and six feature modules, with eight convention
plugin IDs. Common, model and innertube are JVM-only. InnerTube can depend only on
common, Ktor client core, serialization and coroutines. Features depend only on
core modules. The app aggregates features.

Use current stable versions from official repository metadata in one TOML catalog.
Mark unverified values with VERIFY. Use AGP built-in Kotlin, KSP2, JDK 17, API 37
(subject to SDK repository verification), minSdk 26, Compose and Material 3.

Brand restrictions apply to owned package names, app identity and user-facing text.
Approved exceptions: repository declarations, required third-party coordinates and
imports, and the README non-affiliation statement. No Play Services or trackers.

Architecture choice: compiled convention plugins instead of duplicated build
scripts. A second JVM-only convention project in the included build prevents
Android toolchain configuration during explicitly scoped JVM tasks. Android
configuration is the normal default; mixed task requests use the full build unless
the caller explicitly selects -PjvmOnly=true.

An empty typed navigation destination keeps the placeholder app launchable.
Session, networking, persistence and media factories expose signatures only.
The namespace/application ID are read from app.namespace in gradle.properties;
owned Kotlin source packages remain explicit and require refactoring when renamed.

Verification: structural dependency checks, XML/TOML parsing, wrapper checksum,
JVM build without SDK, Android assembleDebug when tools can be installed. Anything
not executed or blocked must be reported as unverified.
```

### `docs/verification.md`

```markdown
# Doğrulama

Kontrol tarihi: 2026-11-01. Bu kayıt yalnızca gerçekten çalıştırılan kontrolleri
başarılı olarak belirtir. Boş sınıflara davranış testi eklenmemiştir.

## Sonuçlar

| Kontrol | Sonuç |
|---|---|
| Gradle Wrapper JAR SHA-256 | Resmî versions/current değeriyle eşleşti |
| JDK 17 arşiv SHA-256 | Sağlayıcının metadata değeriyle eşleşti |
| 48 doğrudan sürümlü dependency POM'u | Resmî depolarda bulundu |
| 8 sürümsüz dependency alias'ı | Compose/OkHttp BOM yönetiminde |
| TOML ve 17 manifest/resource XML dosyası | Ayrıştırıldı |
| 18 ürün modülü, bağımlılık yönleri | Döngü ve feature-to-feature kenarı yok |
| common/model/innertube JVM sınırları | Android import/manifest/Android plugin yok |
| Ürün kaynakları | Java dosyası ve yasak marka adı yok |
| SDK olmadan :core:innertube:build | BUILD SUCCESSFUL; son komut 19 saniye, 13 görev; test görevi NO-SOURCE |
| Tüm modüllerde ktlintFormat | BUILD SUCCESSFUL; 103 görev |
| Android assembleDebug | BUILD SUCCESSFUL; son sade komut 3 saniye, 500 görev up-to-date, configuration cache yeniden kullanıldı |
| Release APK ve cihaz/emülatör testi | Çalıştırılmadı, doğrulanmadı |

SDK'sız komutta ANDROID_HOME ve ANDROID_SDK_ROOT ortam değişkenleri kaldırılmış,
local.properties kullanılmamış ve yalnızca JVM convention projesi yapılandırılmıştır.
Araçlar geçici .scaffold klasöründe tutulmuştur; uygulama kaynaklarına dahil değildir.

İlk başarılı Android derlemesi 6 dakika 25 saniyede 508 görevle tamamlandı
(419 çalıştırıldı, 79 cache, 10 up-to-date). Biçimlendirme sonrası hiçbir ek
Gradle seçeneği olmadan `gradlew.bat assembleDebug` tekrar başarıyla çalıştı.
Hilt ve Room'un KSP görevleri gerçek derlemede çalıştı; bu sonuç boş iskeletin
derleme uyumunu doğrular, gelecekteki uygulama davranışını doğrulamaz.

Oluşan APK'lar:

- app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
- app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk
- app/build/outputs/apk/debug/app-x86_64-debug.apk
- app/build/outputs/apk/debug/app-universal-debug.apk

## assembleDebug çalıştırma adımları

1. JDK 17 kurun ve JAVA_HOME değerini bu JDK'ya yönlendirin.
2. Android SDK Manager'da katalogdaki SDK Platform'u kurun. Şu anki açık seçim
   `platforms;android-37.0` paketidir. API 37 minor SDK'ları için güncel SDK Manager
   kullanın. AGP'nin gerektirdiği Build Tools ve platform-tools paketlerini kurun.
3. SDK lisanslarını SDK Manager üzerinden kabul edin.
4. ANDROID_HOME veya local.properties/sdk.dir ile SDK yolunu tanımlayın.
5. Proje kökünde Windows'ta `.\gradlew.bat assembleDebug`, Linux/macOS'ta
   `chmod +x gradlew` ardından `./gradlew assembleDebug` çalıştırın.
6. SDK'sız JVM kontrolü için `./gradlew :core:innertube:build` çalıştırın.

Bu oturumda ağ el sıkışması beklemelerini sınırlamak için Android denemesinde
`-Dorg.gradle.internal.http.connectionTimeout=10000`,
`-Dorg.gradle.internal.http.socketTimeout=15000` ve
`-Djava.net.preferIPv4Stack=true` komut seçenekleri de kullanılmıştır.
Bunlar proje ayarlarına eklenmemiştir.

## VERIFY listesi

- compileSdk = 37: SDK artifacti yayımlanmış; en güncel kararlı OS/API hedefi
  iddiası, SDK kurulum sayfasındaki Preview ifadesi nedeniyle kesinleştirilmedi.
- targetSdk = 37: aynı kararlı hedef teyidi gerekiyor.
- compileSdkMinor = 0: 37.0 paketi açıkça seçildi; repository listesinde bulunan
  37.1/37.2 sürümlerinden hangisinin son kararlı minor API olduğu teyit edilmeli.

Üçüncü taraf kütüphane/plugin sürümleri tahmin edilmedi. Metadata ve kaynak
bağlantıları docs/versions.md içindedir. Sürüm yayımlanma kontrolü, tüm araç
birleşiminin derleme veya çalışma zamanı doğrulamasının yerine geçmez.

## Bilerek ertelenenler

- InnerTube endpoint hostları ve gerçek browse/search/next/player/queue istekleri.
- SAPISIDHASH, stream URL imza/n-param çözümü ve herhangi bir JS motoru.
- WebView giriş akışı, CookieManager okuma ve oturum uygulaması.
- Tink anahtar yönetimi ve şifreli DataStore serializer'ları.
- Room entity/DAO/gerçek veritabanı, schema dosyaları ve repository uygulamaları.
- ExoPlayer, MediaSession, DataSource ve SimpleCache kurulumu.
- Gerçek UI, feature navigation bağlantıları ve WorkManager işleri.
- baselineprofile modülü, release imzalama ve dağıtım yapılandırması.

## Uygulama kararları ve inceleme

Boş dizinde Git deposu bulunmadığı için verilen çalışma köküne yazıldı; commit,
branch, push veya yayın yapılmadı. Derleme ayarları ve placeholder'lar için
uygulamayı tekrar eden birim testleri yerine gerçek Gradle ve yapısal kontroller
kullanıldı. Kapsam dışı iş mantığı eklenmedi.

AGP built-in Kotlin ile KGP'nin ortak üst classloader'da bulunması gerektiğinden
Android kapsamına koşullu AGP buildscript classpath'i eklendi. JVM kapsamı bu
artifacti ve Android convention projesini yüklemez. Serialization ve ktlint'in
görebildiği KGP sürümü kök plugin alias'larıyla katalogdan seçilir.

Zorunlu uppercase PLACEHOLDER paketi ve yorumdan oluşan rezerv dosyalar için
ktlint'in package-name ve no-empty-file kuralları yalnızca kaynak Kotlin
dosyalarında devre dışı bırakıldı. Diğer ktlint kuralları açıktır.

İstenen app.namespace/applicationId kökü tek Gradle özelliğinden yönetilir.
Kotlin paketleri de değiştirilecekse IDE refactor işlemi gerekir; manifestteki
tam sınıf adları README'de açıklanmıştır. Sadece kimlik değişikliği mevcut sınıf
çözümlemesini bozmaz.

Bağımsız salt-okunur inceleme önemli bir yapısal sorun bulmadı. Açıkça verilen
-PjvmOnly=true seçeneğinin karma görev isteğine üstün gelmesiyle ilgili belge
ifadesi düzeltildi. Ertelenmiş inceleme bulgusu yoktur.
```

### `docs/versions.md`

```markdown
# Sürüm kaynakları

Kontrol tarihi: 2026-11-01. Kararlı sürümler, sayısal Maven sürümleri arasından seçildi; alpha/beta/rc hariç tutuldu. BOM yönetimindeki bağımlılıklar ayrıca sürümlenmedi.

| Katalog anahtarı | Sürüm | Kaynak | Durum |
|---|---|---|---|
| agp | 9.5.0 | [kaynak](https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/maven-metadata.xml) | doğrulandı |
| kotlin | 2.4.21 | [kaynak](https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-gradle-plugin/maven-metadata.xml) | doğrulandı |
| ksp | 2.3.13 | [kaynak](https://repo.maven.apache.org/maven2/com/google/devtools/ksp/symbol-processing-gradle-plugin/maven-metadata.xml) | doğrulandı |
| hilt | 2.60.1 | [kaynak](https://repo.maven.apache.org/maven2/com/google/dagger/hilt-android/maven-metadata.xml) | doğrulandı |
| composeBom | 2026.09.00 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/maven-metadata.xml) | doğrulandı |
| icons | 1.7.8 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/compose/material/material-icons-extended/maven-metadata.xml) | doğrulandı |
| activity | 1.13.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/activity/activity-compose/maven-metadata.xml) | doğrulandı |
| lifecycle | 2.11.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-compose/maven-metadata.xml) | doğrulandı |
| navigation | 2.10.2 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/navigation/navigation-compose/maven-metadata.xml) | doğrulandı |
| androidxHilt | 1.4.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/hilt/hilt-work/maven-metadata.xml) | doğrulandı |
| hiltNavigation | 1.4.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/hilt/hilt-navigation-compose/maven-metadata.xml) | doğrulandı |
| coroutines | 1.11.0 | [kaynak](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-core/maven-metadata.xml) | doğrulandı |
| serialization | 1.12.0 | [kaynak](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml) | doğrulandı |
| ktor | 3.6.1 | [kaynak](https://repo.maven.apache.org/maven2/io/ktor/ktor-client-core/maven-metadata.xml) | doğrulandı |
| okhttp | 5.5.1 | [kaynak](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp-bom/maven-metadata.xml) | doğrulandı |
| media3 | 1.11.1 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/media3/media3-exoplayer/maven-metadata.xml) | doğrulandı |
| media3Compose | 1.11.1 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/media3/media3-ui-compose/maven-metadata.xml) | doğrulandı |
| room | 2.8.5 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/room/room-runtime/maven-metadata.xml) | doğrulandı |
| datastore | 1.3.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-core/maven-metadata.xml) | doğrulandı |
| tink | 1.24.0 | [kaynak](https://repo.maven.apache.org/maven2/com/google/crypto/tink/tink-android/maven-metadata.xml) | doğrulandı |
| webkit | 1.18.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/webkit/webkit/maven-metadata.xml) | doğrulandı |
| coil | 3.6.3 | [kaynak](https://repo.maven.apache.org/maven2/io/coil-kt/coil3/coil-compose/maven-metadata.xml) | doğrulandı |
| work | 2.12.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/work/work-runtime-ktx/maven-metadata.xml) | doğrulandı |
| profileinstaller | 1.4.1 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/profileinstaller/profileinstaller/maven-metadata.xml) | doğrulandı |
| baselineprofile | 1.5.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/baselineprofile/androidx.baselineprofile.gradle.plugin/maven-metadata.xml) | doğrulandı |
| junit | 4.13.2 | [kaynak](https://repo.maven.apache.org/maven2/junit/junit/maven-metadata.xml) | doğrulandı |
| turbine | 1.2.1 | [kaynak](https://repo.maven.apache.org/maven2/app/cash/turbine/turbine/maven-metadata.xml) | doğrulandı |
| mockk | 1.14.11 | [kaynak](https://repo.maven.apache.org/maven2/io/mockk/mockk/maven-metadata.xml) | doğrulandı |
| androidxJunit | 1.3.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/test/ext/junit/maven-metadata.xml) | doğrulandı |
| testRunner | 1.7.0 | [kaynak](https://dl.google.com/dl/android/maven2/androidx/test/runner/maven-metadata.xml) | doğrulandı |
| ktlintPlugin | 14.2.0 | [kaynak](https://plugins.gradle.org/plugin/org.jlleitschuh.gradle.ktlint) | doğrulandı |
| ktlint | 1.8.0 | [kaynak](https://repo.maven.apache.org/maven2/com/pinterest/ktlint/ktlint-cli/maven-metadata.xml) | doğrulandı |
| brotli | 5.5.1 | [kaynak](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp-brotli/maven-metadata.xml) | doğrulandı |
| gradle | 9.8.2 | [kaynak](https://services.gradle.org/versions/current) | doğrulandı |
| compileSdk | 37 | [kaynak](https://developer.android.com/about/versions/17/setup-sdk) | VERIFY |
| compileSdkMinor | 0 | [SDK repository](https://dl.google.com/android/repository/repository2-4.xml) | VERIFY: en güncel kararlı minor API seçimi |
| targetSdk | 37 | [kaynak](https://developer.android.com/about/versions/17/setup-sdk) | VERIFY |
| minSdk | 26 | Kullanıcı gereksinimi | sabit gereksinim |
| jdk | 17 | Kullanıcı gereksinimi | sabit gereksinim |
| appVersion | 0.1.0 | Projenin başlangıç sürümü | üçüncü taraf sürümü değildir |
| appVersionCode | 1 | Projenin başlangıç sürüm kodu | üçüncü taraf sürümü değildir |

SDK sayfasında hâlâ Preview ifadesi bulunduğundan API 37'nin en güncel kararlı hedef olduğu iddiası VERIFY ile tutuldu. Resmî SDK repository dosyasında android-37.0 paketi channel-0, boş codename ve PreviewSdkInt=0 ile yayımlanıyor; aynı listede 37.1/37.2 paketleri de bulunduğundan son kararlı minor API seçimi ayrıca teyit edilmeli. Bu iskelet açıkça 37.0 SDK paketini seçer ve targetSdk=37 kullanır. Room 2.x koordinatları istendiğinden room3 grubuna geçilmedi. Material icons extended için son yayımlanmış kararlı sürüm kullanılır; BOM sürümüyle aynı numarayı taşıması gerekmez. Media3 ui-compose için kararlı artifact metadata doğrulandı. Brotli desteği OkHttp Brotli artifacti ile ayrılmıştır; istemci yapılandırması bu görevde yazılmaz.
```

### `feature/auth/build.gradle.kts`

```kotlin
plugins {
    id("app.android.feature")
}

dependencies {
    implementation(projects.core.auth)
}
```

### `feature/auth/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `feature/auth/src/main/kotlin/dev/PLACEHOLDER/app/feature/auth/AuthViewModel.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.auth

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor() : ViewModel()
```

### `feature/auth/src/main/kotlin/dev/PLACEHOLDER/app/feature/auth/navigation/AuthRoute.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.auth.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AuthRoute
```

### `feature/auth/src/main/kotlin/dev/PLACEHOLDER/app/feature/auth/ui/AuthScreen.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.auth.ui

import androidx.compose.runtime.Composable

@Composable
fun AuthScreen() {
    // TODO: Implement the screen in a later task.
}
```

### `feature/home/build.gradle.kts`

```kotlin
plugins {
    id("app.android.feature")
}
```

### `feature/home/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `feature/home/src/main/kotlin/dev/PLACEHOLDER/app/feature/home/HomeViewModel.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.home

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor() : ViewModel()
```

### `feature/home/src/main/kotlin/dev/PLACEHOLDER/app/feature/home/navigation/HomeRoute.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.home.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute
```

### `feature/home/src/main/kotlin/dev/PLACEHOLDER/app/feature/home/ui/HomeScreen.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.home.ui

import androidx.compose.runtime.Composable

@Composable
fun HomeScreen() {
    // TODO: Implement the screen in a later task.
}
```

### `feature/library/build.gradle.kts`

```kotlin
plugins {
    id("app.android.feature")
}
```

### `feature/library/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `feature/library/src/main/kotlin/dev/PLACEHOLDER/app/feature/library/LibraryViewModel.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.library

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor() : ViewModel()
```

### `feature/library/src/main/kotlin/dev/PLACEHOLDER/app/feature/library/navigation/LibraryRoute.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.library.navigation

import kotlinx.serialization.Serializable

@Serializable
data object LibraryRoute
```

### `feature/library/src/main/kotlin/dev/PLACEHOLDER/app/feature/library/ui/LibraryScreen.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.library.ui

import androidx.compose.runtime.Composable

@Composable
fun LibraryScreen() {
    // TODO: Implement the screen in a later task.
}
```

### `feature/player/build.gradle.kts`

```kotlin
plugins {
    id("app.android.feature")
}

dependencies {
    implementation(projects.core.media)
    implementation(libs.media3.ui.compose)
}
```

### `feature/player/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `feature/player/src/main/kotlin/dev/PLACEHOLDER/app/feature/player/navigation/PlayerRoute.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.player.navigation

import kotlinx.serialization.Serializable

@Serializable
data object PlayerRoute
```

### `feature/player/src/main/kotlin/dev/PLACEHOLDER/app/feature/player/PlayerViewModel.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.player

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor() : ViewModel()
```

### `feature/player/src/main/kotlin/dev/PLACEHOLDER/app/feature/player/ui/PlayerScreen.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.player.ui

import androidx.compose.runtime.Composable

@Composable
fun PlayerScreen() {
    // TODO: Implement the screen in a later task.
}
```

### `feature/search/build.gradle.kts`

```kotlin
plugins {
    id("app.android.feature")
}
```

### `feature/search/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `feature/search/src/main/kotlin/dev/PLACEHOLDER/app/feature/search/navigation/SearchRoute.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.search.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SearchRoute
```

### `feature/search/src/main/kotlin/dev/PLACEHOLDER/app/feature/search/SearchViewModel.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.search

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor() : ViewModel()
```

### `feature/search/src/main/kotlin/dev/PLACEHOLDER/app/feature/search/ui/SearchScreen.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.search.ui

import androidx.compose.runtime.Composable

@Composable
fun SearchScreen() {
    // TODO: Implement the screen in a later task.
}
```

### `feature/settings/build.gradle.kts`

```kotlin
plugins {
    id("app.android.feature")
}
```

### `feature/settings/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

### `feature/settings/src/main/kotlin/dev/PLACEHOLDER/app/feature/settings/navigation/SettingsRoute.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.settings.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute
```

### `feature/settings/src/main/kotlin/dev/PLACEHOLDER/app/feature/settings/SettingsViewModel.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor() : ViewModel()
```

### `feature/settings/src/main/kotlin/dev/PLACEHOLDER/app/feature/settings/ui/SettingsScreen.kt`

```kotlin
package dev.PLACEHOLDER.app.feature.settings.ui

import androidx.compose.runtime.Composable

@Composable
fun SettingsScreen() {
    // TODO: Implement the screen in a later task.
}
```

### `gradle/libs.versions.toml`

```toml
# Verified against official repositories on 2026-11-01. See docs/versions.md.
[versions]
agp = "9.5.0"
kotlin = "2.4.21"
ksp = "2.3.13"
hilt = "2.60.1"
composeBom = "2026.09.00"
icons = "1.7.8"
activity = "1.13.0"
lifecycle = "2.11.0"
navigation = "2.10.2"
androidxHilt = "1.4.0"
hiltNavigation = "1.4.0"
coroutines = "1.11.0"
serialization = "1.12.0"
ktor = "3.6.1"
okhttp = "5.5.1"
media3 = "1.11.1"
media3Compose = "1.11.1"
room = "2.8.5"
datastore = "1.3.0"
tink = "1.24.0"
webkit = "1.18.0"
coil = "3.6.3"
work = "2.12.0"
profileinstaller = "1.4.1"
baselineprofile = "1.5.0"
junit = "4.13.2"
turbine = "1.2.1"
mockk = "1.14.11"
androidxJunit = "1.3.0"
testRunner = "1.7.0"
ktlintPlugin = "14.2.0"
ktlint = "1.8.0"
brotli = "5.5.1"
gradle = "9.8.2"
compileSdk = "37" # VERIFY: stable SDK status requires repository confirmation.
compileSdkMinor = "0" # VERIFY: latest stable minor API designation requires release-note confirmation.
targetSdk = "37" # VERIFY: stable SDK status requires repository confirmation.
minSdk = "26"
jdk = "17"
appVersion = "0.1.0"
appVersionCode = "1"

[libraries]
android-gradlePlugin = { module = "com.android.tools.build:gradle", version.ref = "agp" }
kotlin-gradlePlugin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
kotlin-compose-gradlePlugin = { module = "org.jetbrains.kotlin:compose-compiler-gradle-plugin", version.ref = "kotlin" }
kotlin-serialization-gradlePlugin = { module = "org.jetbrains.kotlin:kotlin-serialization", version.ref = "kotlin" }
ksp-gradlePlugin = { module = "com.google.devtools.ksp:symbol-processing-gradle-plugin", version.ref = "ksp" }
hilt-gradlePlugin = { module = "com.google.dagger:hilt-android-gradle-plugin", version.ref = "hilt" }
room-gradlePlugin = { module = "androidx.room:room-gradle-plugin", version.ref = "room" }
compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }
compose-ui = { module = "androidx.compose.ui:ui" }
compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
compose-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
compose-material3 = { module = "androidx.compose.material3:material3" }
compose-icons-extended = { module = "androidx.compose.material:material-icons-extended", version.ref = "icons" }
compose-ui-test-junit4 = { module = "androidx.compose.ui:ui-test-junit4" }
compose-ui-test-manifest = { module = "androidx.compose.ui:ui-test-manifest" }
activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activity" }
lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycle" }
lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigation" }
hilt-android = { module = "com.google.dagger:hilt-android", version.ref = "hilt" }
hilt-compiler = { module = "com.google.dagger:hilt-compiler", version.ref = "hilt" }
hilt-navigation-compose = { module = "androidx.hilt:hilt-navigation-compose", version.ref = "hiltNavigation" }
hilt-work = { module = "androidx.hilt:hilt-work", version.ref = "androidxHilt" }
androidx-hilt-compiler = { module = "androidx.hilt:hilt-compiler", version.ref = "androidxHilt" }
coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "coroutines" }
coroutines-android = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android", version.ref = "coroutines" }
coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "coroutines" }
serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "serialization" }
ktor-client-core = { module = "io.ktor:ktor-client-core", version.ref = "ktor" }
ktor-client-okhttp = { module = "io.ktor:ktor-client-okhttp", version.ref = "ktor" }
ktor-client-contentNegotiation = { module = "io.ktor:ktor-client-content-negotiation", version.ref = "ktor" }
ktor-serialization-json = { module = "io.ktor:ktor-serialization-kotlinx-json", version.ref = "ktor" }
ktor-client-encoding = { module = "io.ktor:ktor-client-encoding", version.ref = "ktor" }
ktor-client-logging = { module = "io.ktor:ktor-client-logging", version.ref = "ktor" }
okhttp-bom = { module = "com.squareup.okhttp3:okhttp-bom", version.ref = "okhttp" }
okhttp = { module = "com.squareup.okhttp3:okhttp" }
okhttp-brotli = { module = "com.squareup.okhttp3:okhttp-brotli" }
media3-exoplayer = { module = "androidx.media3:media3-exoplayer", version.ref = "media3" }
media3-session = { module = "androidx.media3:media3-session", version.ref = "media3" }
media3-datasource-okhttp = { module = "androidx.media3:media3-datasource-okhttp", version.ref = "media3" }
media3-ui-compose = { module = "androidx.media3:media3-ui-compose", version.ref = "media3Compose" }
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
datastore-core = { module = "androidx.datastore:datastore-core", version.ref = "datastore" }
tink-android = { module = "com.google.crypto.tink:tink-android", version.ref = "tink" }
webkit = { module = "androidx.webkit:webkit", version.ref = "webkit" }
coil-compose = { module = "io.coil-kt.coil3:coil-compose", version.ref = "coil" }
coil-network-okhttp = { module = "io.coil-kt.coil3:coil-network-okhttp", version.ref = "coil" }
work-runtime-ktx = { module = "androidx.work:work-runtime-ktx", version.ref = "work" }
profileinstaller = { module = "androidx.profileinstaller:profileinstaller", version.ref = "profileinstaller" }
junit = { module = "junit:junit", version.ref = "junit" }
turbine = { module = "app.cash.turbine:turbine", version.ref = "turbine" }
mockk = { module = "io.mockk:mockk", version.ref = "mockk" }
androidx-test-junit = { module = "androidx.test.ext:junit", version.ref = "androidxJunit" }
androidx-test-runner = { module = "androidx.test:runner", version.ref = "testRunner" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
room = { id = "androidx.room", version.ref = "room" }
baselineprofile = { id = "androidx.baselineprofile", version.ref = "baselineprofile" }
ktlint = { id = "org.jlleitschuh.gradle.ktlint", version.ref = "ktlintPlugin" }
```

### `gradle/wrapper/gradle-wrapper.jar`

İkili dosyanın kayıpsız Base64 içeriği. SHA-256: `3b8a25775a69158b5ad2b1d17a80a88dc7b40a352a73eb27d06c612a7ce68e98`.

```base64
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
Km6TCNz3afwk/bzUGWjSfFvBGtajFncULGE58soMjO5VZUjs0OAZctHYng0cXciXXI/Gm+2E9Nqe
cn+0R54ES9FzjJFHSpKXj3QcIYw4KmQ3aFdGnBaQq3W758htnCFfP0PxM0EMdbJJ+sfpy0dcJkUG
EuQB7dop8oXSEDc+YOUrVru1N4XSOdRTFIe4O0TlI0oTuPYn/GlEQyObRWztJ4rRaSnSfHrgeMVH
afFfUEsHCA6K3lYYAgAAWQMAAFBLAwQUAAgICAAAACEAAAAAAAAAAAAAAAAAMgAJAG9yZy9ncmFk
bGUvY2xpL0NvbW1hbmRMaW5lUGFyc2VyJFBhcnNlclN0YXRlLmNsYXNzVVQFAAEAAAAAhVFNSwMx
EJ3YT2ur9evoZfFQpe2CWqhVPCh6KlWsePCW3Z1uU7NJyW4FEQv+JE+CB3+AP0qc3VKtUDCQmczL
m5fMzOfX+wcAHMAmg5fx+Lr5ZDncvUflWS3L7VlVy9XBUEgeCa1qgfaQcIMSeYh02edhze2jex+O
gtBq9bgMsWoN/VrAhzURa2Bj79Bx9olrmtP83khKAh7QhKRKQLPeqO83rOc8MAaFrh4ZFy+ERAZV
bXzbN9yTaLtS2Gc6CLjy2kLhFTchmu2J60Y8whykGZQH/IHbkivfvnQG6EY5yDLIHgslohMGqcrO
bRHysFiAHBSIHvBHByndRJfDuEgGm5X2r0Y3MkL5Rzt3DEpa/eHdzeHNyWz/W8JEcKaQIwZLWnW0
mj51Ou9L/wv/lSxrNUM5Vx6D9BlNhMFKDHRGgYPmhjsSqY0Zak+8MsDibpFdp2iLPIvR3TdYeqUD
gw2y2QRmlFaEEsRTWIaVxJdhNWGt/UiUkpj2a6JPEyG7AKlvUEsHCOsmSnSAAQAAigIAAFBLAwQU
AAgICAAAACEAAAAAAAAAAAAAAAAAPwAJAG9yZy9ncmFkbGUvY2xpL0NvbW1hbmRMaW5lUGFyc2Vy
JFVua25vd25PcHRpb25QYXJzZXJTdGF0ZS5jbGFzc1VUBQABAAAAAJVTbU8TQRB+lraUlrNYypsK
iidqW9oeAYm8GBMkMSY2YEQxEBOzvdseB/fS7F1RYyTx//gBk4KJH/wB/ijj3FGgQZKGXG5nbmae
Z56dvf3z99dvAI8ww/Dt4OD1whe1xvU94RrqkqrX1ZKqe07DsnlgeW7Z8QxBcSlswX1ByR3ul/Ud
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
ZXJPcHRpb25zLmNsYXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhADvx0rxlAwAA0AcAADwACQAA
AAAAAAAAAAAAIxYAAG9yZy9ncmFkbGUvY2xpL0NvbW1hbmRMaW5lUGFyc2VyJEJlZm9yZUZpcnN0
U3ViQ29tbWFuZC5jbGFzc1VUBQABAAAAAFBLAQIUABQACAgIAAAAIQC/Vfb9ygYAAGcOAAA9AAkA
AAAAAAAAAAAAAPsZAABvcmcvZ3JhZGxlL2NsaS9Db21tYW5kTGluZVBhcnNlciRLbm93bk9wdGlv
blBhcnNlclN0YXRlLmNsYXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhAOX+FrA4AgAAggQAADwA
CQAAAAAAAAAAAAAAOSEAAG9yZy9ncmFkbGUvY2xpL0NvbW1hbmRMaW5lUGFyc2VyJE1pc3NpbmdP
cHRpb25BcmdTdGF0ZS5jbGFzc1VUBQABAAAAAFBLAQIUABQACAgIAAAAIQCcp5NdvgIAACsFAAA9
AAkAAAAAAAAAAAAAAOQjAABvcmcvZ3JhZGxlL2NsaS9Db21tYW5kTGluZVBhcnNlciRPcHRpb25B
d2FyZVBhcnNlclN0YXRlLmNsYXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhAHTbTIB3AQAAOQIA
ADgACQAAAAAAAAAAAAAAFicAAG9yZy9ncmFkbGUvY2xpL0NvbW1hbmRMaW5lUGFyc2VyJE9wdGlv
blBhcnNlclN0YXRlLmNsYXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhAA6K3lYYAgAAWQMAADMA
CQAAAAAAAAAAAAAA/CgAAG9yZy9ncmFkbGUvY2xpL0NvbW1hbmRMaW5lUGFyc2VyJE9wdGlvblN0
cmluZy5jbGFzc1VUBQABAAAAAFBLAQIUABQACAgIAAAAIQDrJkp0gAEAAIoCAAAyAAkAAAAAAAAA
AAAAAH4rAABvcmcvZ3JhZGxlL2NsaS9Db21tYW5kTGluZVBhcnNlciRQYXJzZXJTdGF0ZS5jbGFz
c1VUBQABAAAAAFBLAQIUABQACAgIAAAAIQCvFpiWaAIAALgEAAA/AAkAAAAAAAAAAAAAAGctAABv
cmcvZ3JhZGxlL2NsaS9Db21tYW5kTGluZVBhcnNlciRVbmtub3duT3B0aW9uUGFyc2VyU3RhdGUu
Y2xhc3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEA96txNgsFAAAMCQAAJgAJAAAAAAAAAAAAAABF
MAAAb3JnL2dyYWRsZS9jbGkvQ29tbWFuZExpbmVQYXJzZXIuY2xhc3NVVAUAAQAAAABQSwECFAAU
AAgICAAAACEAnq78NesEAABZCQAAJgAJAAAAAAAAAAAAAACtNQAAb3JnL2dyYWRsZS9jbGkvUGFy
c2VkQ29tbWFuZExpbmUuY2xhc3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEAdNUF+0MBAACTAQAA
LAAJAAAAAAAAAAAAAAD1OgAAb3JnL2dyYWRsZS9jbGkvUGFyc2VkQ29tbWFuZExpbmVPcHRpb24u
Y2xhc3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEAYMTd1AwFAAA2CAAAMwAJAAAAAAAAAAAAAACb
PAAAb3JnL2dyYWRsZS9pbnRlcm5hbC9maWxlL1BhdGhUcmF2ZXJzYWxDaGVja2VyLmNsYXNzVVQF
AAEAAAAAUEsBAhQAFAAICAgAAAAhADW46vafAQAAKwIAAEEACQAAAAAAAAAAAAAAEUIAAG9yZy9n
cmFkbGUvaW50ZXJuYWwvZmlsZS9sb2NraW5nL0V4Y2x1c2l2ZUZpbGVBY2Nlc3NNYW5hZ2VyLmNs
YXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhADlauJ4cBgAAcwsAADEACQAAAAAAAAAAAAAAKEQA
AG9yZy9ncmFkbGUvdXRpbC9pbnRlcm5hbC9XcmFwcGVyQ3JlZGVudGlhbHMuY2xhc3NVVAUAAQAA
AABQSwECFAAUAAgICAAAACEAo6OuTugCAADNBAAAPgAJAAAAAAAAAAAAAACsSgAAb3JnL2dyYWRs
ZS91dGlsL2ludGVybmFsL1dyYXBwZXJEaXN0cmlidXRpb25VcmxDb252ZXJ0ZXIuY2xhc3NVVAUA
AQAAAABQSwECFAAUAAgICAAAACEAZk3OrIABAAAFAgAALwAJAAAAAAAAAAAAAAAJTgAAb3JnL2dy
YWRsZS93cmFwcGVyL0Jvb3RzdHJhcE1haW5TdGFydGVyJDEuY2xhc3NVVAUAAQAAAABQSwECFAAU
AAgICAAAACEAKnyulD8DAAAFBQAAQQAJAAAAAAAAAAAAAADvTwAAb3JnL2dyYWRsZS93cmFwcGVy
L0Rvd25sb2FkJERlZmF1bHREb3dubG9hZFByb2dyZXNzTGlzdGVuZXIuY2xhc3NVVAUAAQAAAABQ
SwECFAAUAAgICAAAACEAmiu5hggDAABKBQAANAAJAAAAAAAAAAAAAACmUwAAb3JnL2dyYWRsZS93
cmFwcGVyL0Rvd25sb2FkJFByb3h5QXV0aGVudGljYXRvci5jbGFzc1VUBQABAAAAAFBLAQIUABQA
CAgIAAAAIQC5PN4B4w4AALccAAAhAAkAAAAAAAAAAAAAABlXAABvcmcvZ3JhZGxlL3dyYXBwZXIv
RG93bmxvYWQuY2xhc3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEAUj40oMkBAACZAgAALQAJAAAA
AAAAAAAAAABUZgAAb3JnL2dyYWRsZS93cmFwcGVyL0dyYWRsZVVzZXJIb21lTG9va3VwLmNsYXNz
VVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhAMlaU5zoAAAAEwEAADEACQAAAAAAAAAAAAAAgWgAAG9y
Zy9ncmFkbGUvd3JhcHBlci9HcmFkbGVXcmFwcGVyTWFpbiRBY3Rpb24uY2xhc3NVVAUAAQAAAABQ
SwECFAAUAAgICAAAACEAzs9P05ASAAD4JgAAKgAJAAAAAAAAAAAAAADRaQAAb3JnL2dyYWRsZS93
cmFwcGVyL0dyYWRsZVdyYXBwZXJNYWluLmNsYXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhADz+
rqrOAAAA7AAAACIACQAAAAAAAAAAAAAAwnwAAG9yZy9ncmFkbGUvd3JhcHBlci9JRG93bmxvYWQu
Y2xhc3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEACnU/uVoBAADOAQAALQAJAAAAAAAAAAAAAADp
fQAAb3JnL2dyYWRsZS93cmFwcGVyL0luc3RhbGwkSW5zdGFsbENoZWNrLmNsYXNzVVQFAAEAAAAA
UEsBAhQAFAAICAgAAAAhANVrAi2MHQAAjToAACAACQAAAAAAAAAAAAAAp38AAG9yZy9ncmFkbGUv
d3JhcHBlci9JbnN0YWxsLmNsYXNzVVQFAAEAAAAAUEsBAhQAFAAICAgAAAAhAKvmC8lMAgAAQQQA
AB8ACQAAAAAAAAAAAAAAip0AAG9yZy9ncmFkbGUvd3JhcHBlci9Mb2dnZXIuY2xhc3NVVAUAAQAA
AABQSwECFAAUAAgICAAAACEA4CcwZVABAAC0AQAAJgAJAAAAAAAAAAAAAAAsoAAAb3JnL2dyYWRs
ZS93cmFwcGVyL1BhdGhBc3NlbWJsZXIuY2xhc3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEAaxwK
bzYEAACABwAALgAJAAAAAAAAAAAAAADZoQAAb3JnL2dyYWRsZS93cmFwcGVyL1Byb3BlcnRpZXNG
aWxlSGFuZGxlci5jbGFzc1VUBQABAAAAAFBLAQIUABQACAgIAAAAIQCOMfGNEQIAAAEDAAAtAAkA
AAAAAAAAAAAAAHSmAABvcmcvZ3JhZGxlL3dyYXBwZXIvV3JhcHBlckNvbmZpZ3VyYXRpb24uY2xh
c3NVVAUAAQAAAABQSwECFAAUAAgICAAAACEAXAa4WS8HAAC9DAAAKAAJAAAAAAAAAAAAAADpqAAA
b3JnL2dyYWRsZS93cmFwcGVyL1dyYXBwZXJFeGVjdXRvci5jbGFzc1VUBQABAAAAAFBLBQYAAAAA
IwAjAOANAAB3sAAAAAA=
```

### `gradle/wrapper/gradle-wrapper.properties`

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-9.8.2-bin.zip
distributionSha256Sum=21bd5da2de49b642904077f38c0efdc7778e92b3ed0889392dca61b97e389607
networkTimeout=60000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

### `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
org.gradle.configuration-cache=true
org.gradle.caching=true
org.gradle.parallel=true
android.useAndroidX=true
android.nonTransitiveRClass=true
android.builtInKotlin=true
kotlin.code.style=official
ksp.useKSP2=true
app.namespace=dev.PLACEHOLDER.app
```

### `gradlew`

```text
#!/bin/sh

#
# Copyright © 2015 the original authors.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# SPDX-License-Identifier: Apache-2.0
#

##############################################################################
#
#   gradlew start up script for POSIX generated by Gradle.
#
#   Important for running:
#
#   (1) You need a POSIX-compliant shell to run this script. If your /bin/sh is
#       noncompliant, but you have some other compliant shell such as ksh or
#       bash, then to run this script, type that shell name before the whole
#       command line, like:
#
#           ksh gradlew
#
#       Busybox and similar reduced shells will NOT work, because this script
#       requires all of these POSIX shell features:
#         * functions;
#         * expansions «$var», «${var}», «${var:-default}», «${var+SET}»,
#           «${var#prefix}», «${var%suffix}», and «$( cmd )»;
#         * compound commands having a testable exit status, especially «case»;
#         * various built-in commands including «command», «set», and «ulimit».
#
#   Important for patching:
#
#   (2) This script targets any POSIX shell, so it avoids extensions provided
#       by Bash, Ksh, etc; in particular arrays are avoided.
#
#       The "traditional" practice of packing multiple parameters into a
#       space-separated string is a well documented source of bugs and security
#       problems, so this is (mostly) avoided, by progressively accumulating
#       options in "$@", and eventually passing that to Java.
#
#       Where the inherited environment variables (DEFAULT_JVM_OPTS, JAVA_OPTS,
#       and GRADLE_OPTS) rely on word-splitting, this is performed explicitly;
#       see the in-line comments for details.
#
#       There are tweaks for specific operating systems such as AIX, CygWin,
#       Darwin, MinGW, and NonStop.
#
#   (3) This script is generated from the Groovy template
#       https://github.com/gradle/gradle/blob/3d91ce3b8caaf77ad09f381f43615b715b53f72c/platforms/jvm/plugins-application/src/main/resources/org/gradle/api/internal/plugins/unixStartScript.txt
#       within the Gradle project.
#
#       You can find Gradle at https://github.com/gradle/gradle/.
#
##############################################################################

# Attempt to set APP_HOME

# Resolve links: $0 may be a link
app_path=$0

# Need this for daisy-chained symlinks.
while
    APP_HOME=${app_path%"${app_path##*/}"}  # leaves a trailing /; empty if no leading path
    [ -h "$app_path" ]
do
    ls=$( ls -ld "$app_path" )
    link=${ls#*' -> '}
    case $link in             #(
      /*)   app_path=$link ;; #(
      *)    app_path=$APP_HOME$link ;;
    esac
done

# This is normally unused
# shellcheck disable=SC2034
APP_BASE_NAME=${0##*/}
# Discard cd standard output in case $CDPATH is set (https://github.com/gradle/gradle/issues/25036)
APP_HOME=$( cd -P "${APP_HOME:-./}" > /dev/null && printf '%s\n' "$PWD" ) || exit

# Use the maximum available, or set MAX_FD != -1 to use that value.
MAX_FD=maximum

warn () {
    echo "$*"
} >&2

die () {
    echo
    echo "$*"
    echo
    exit 1
} >&2

# OS specific support (must be 'true' or 'false').
cygwin=false
msys=false
darwin=false
nonstop=false
case "$( uname )" in                #(
  CYGWIN* )         cygwin=true  ;; #(
  Darwin* )         darwin=true  ;; #(
  MSYS* | MINGW* )  msys=true    ;; #(
  NONSTOP* )        nonstop=true ;;
esac



# Determine the Java command to use to start the JVM.
if [ -n "$JAVA_HOME" ] ; then
    if [ -x "$JAVA_HOME/jre/sh/java" ] ; then
        # IBM's JDK on AIX uses strange locations for the executables
        JAVACMD=$JAVA_HOME/jre/sh/java
    else
        JAVACMD=$JAVA_HOME/bin/java
    fi
    if [ ! -x "$JAVACMD" ] ; then
        die "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
    fi
else
    JAVACMD=java
    if ! command -v java >/dev/null 2>&1
    then
        die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
    fi
fi

# Increase the maximum file descriptors if we can.
if ! "$cygwin" && ! "$darwin" && ! "$nonstop" ; then
    case $MAX_FD in #(
      max*)
        # In POSIX sh, ulimit -H is undefined. That's why the result is checked to see if it worked.
        # shellcheck disable=SC2039,SC3045
        MAX_FD=$( ulimit -H -n ) ||
            warn "Could not query maximum file descriptor limit"
    esac
    case $MAX_FD in  #(
      '' | soft) :;; #(
      *)
        # In POSIX sh, ulimit -n is undefined. That's why the result is checked to see if it worked.
        # shellcheck disable=SC2039,SC3045
        ulimit -n "$MAX_FD" ||
            warn "Could not set maximum file descriptor limit to $MAX_FD"
    esac
fi

# Collect all arguments for the java command, stacking in reverse order:
#   * args from the command line
#   * the main class name
#   * -classpath
#   * -D...appname settings
#   * --module-path (only if needed)
#   * DEFAULT_JVM_OPTS, JAVA_OPTS, and GRADLE_OPTS environment variables.

# For Cygwin or MSYS, switch paths to Windows format before running java
if "$cygwin" || "$msys" ; then
    APP_HOME=$( cygpath --path --mixed "$APP_HOME" )

    JAVACMD=$( cygpath --unix "$JAVACMD" )

    # Now convert the arguments - kludge to limit ourselves to /bin/sh
    for arg do
        if
            case $arg in                                #(
              -*)   false ;;                            # don't mess with options #(
              /?*)  t=${arg#/} t=/${t%%/*}              # looks like a POSIX filepath
                    [ -e "$t" ] ;;                      #(
              *)    false ;;
            esac
        then
            arg=$( cygpath --path --ignore --mixed "$arg" )
        fi
        # Roll the args list around exactly as many times as the number of
        # args, so each arg winds up back in the position where it started, but
        # possibly modified.
        #
        # NB: a `for` loop captures its iteration list before it begins, so
        # changing the positional parameters here affects neither the number of
        # iterations, nor the values presented in `arg`.
        shift                   # remove old arg
        set -- "$@" "$arg"      # push replacement arg
    done
fi


# Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
DEFAULT_JVM_OPTS='-Dfile.encoding=UTF-8 "-Xmx64m" "-Xms64m"'

# Collect all arguments for the java command:
#   * DEFAULT_JVM_OPTS, JAVA_OPTS, and optsEnvironmentVar are not allowed to contain shell fragments,
#     and any embedded shellness will be escaped.
#   * For example: A user cannot expect ${Hostname} to be expanded, as it is an environment variable and will be
#     treated as '${Hostname}' itself on the command line.

set -- \
        "-Dorg.gradle.appname=$APP_BASE_NAME" \
        -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
        "$@"

# Stop when "xargs" is not available.
if ! command -v xargs >/dev/null 2>&1
then
    die "xargs is not available"
fi

# Use "xargs" to parse quoted args.
#
# With -n1 it outputs one arg per line, with the quotes and backslashes removed.
#
# In Bash we could simply go:
#
#   readarray ARGS < <( xargs -n1 <<<"$var" ) &&
#   set -- "${ARGS[@]}" "$@"
#
# but POSIX shell has neither arrays nor command substitution, so instead we
# post-process each arg (as a line of input to sed) to backslash-escape any
# character that might be a shell metacharacter, then use eval to reverse
# that process (while maintaining the separation between arguments), and wrap
# the whole thing up as a single "set" statement.
#
# This will of course break if any of these variables contains a newline or
# an unmatched quote.
#

eval "set -- $(
        printf '%s\n' "$DEFAULT_JVM_OPTS $JAVA_OPTS $GRADLE_OPTS" |
        xargs -n1 |
        sed ' s~[^-[:alnum:]+,./:=@_]~\\&~g; ' |
        tr '\n' ' '
    )" '"$@"'

exec "$JAVACMD" "$@"
```

### `gradlew.bat`

```bat
@rem
@rem Copyright 2015 the original author or authors.
@rem
@rem Licensed under the Apache License, Version 2.0 (the "License");
@rem you may not use this file except in compliance with the License.
@rem You may obtain a copy of the License at
@rem
@rem      https://www.apache.org/licenses/LICENSE-2.0
@rem
@rem Unless required by applicable law or agreed to in writing, software
@rem distributed under the License is distributed on an "AS IS" BASIS,
@rem WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
@rem See the License for the specific language governing permissions and
@rem limitations under the License.
@rem
@rem SPDX-License-Identifier: Apache-2.0
@rem

@if "%DEBUG%"=="" @echo off
@rem ##########################################################################
@rem
@rem  gradlew startup script for Windows
@rem
@rem ##########################################################################

@rem Set local scope for the variables, and ensure extensions are enabled
setlocal EnableExtensions

@rem Catch executions from older scripts and ensure they exit cleanly.
@rem This can be removed once we can be reasonably confident that few people
@rem will be migrating directly to this new wrapper.
goto afterSafetyNet
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
goto exitWithErrorLevel
:afterSafetyNet

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
@rem This is normally unused
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

@rem Resolve any "." and ".." in APP_HOME to make it shorter.
for %%i in ("%APP_HOME%") do set APP_HOME=%%~fi

@rem Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
set DEFAULT_JVM_OPTS=-Dfile.encoding=UTF-8 "-Xmx64m" "-Xms64m"

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if %ERRORLEVEL% equ 0 goto execute

1>&2 echo.
1>&2 echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
1>&2 echo.
1>&2 echo Please set the JAVA_HOME variable in your environment to match the
1>&2 echo location of your Java installation.

"%COMSPEC%" /c exit 1
goto exitWithErrorLevel

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%/bin/java.exe

if exist "%JAVA_EXE%" goto execute

1>&2 echo.
1>&2 echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME%
1>&2 echo.
1>&2 echo Please set the JAVA_HOME variable in your environment to match the
1>&2 echo location of your Java installation.

"%COMSPEC%" /c exit 1
goto exitWithErrorLevel

:execute
@rem Setup the command line



@rem Execute gradlew
@rem endlocal doesn't take effect until after the line is parsed and variables are expanded
@rem which allows us to clear the local environment before executing the java command
endlocal & "%JAVA_EXE%" %DEFAULT_JVM_OPTS% %JAVA_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -jar "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" %* & call :exitWithErrorLevel & goto exitWithErrorLevel

@rem This label must not be changed. We rely on old scripts being able to jump to this point.
:exitWithErrorLevel
@rem Use "%COMSPEC%" /c exit to allow operators to work properly in scripts
"%COMSPEC%" /c exit %ERRORLEVEL%
```

### `LICENSE`

```text
GNU GENERAL PUBLIC LICENSE
Version 3, 29 June 2007

Copyright © 2007 Free Software Foundation, Inc. <https://fsf.org/>

Everyone is permitted to copy and distribute verbatim copies of this license document, but changing it is not allowed.

Preamble

The GNU General Public License is a free, copyleft license for software and other kinds of works.

The licenses for most software and other practical works are designed to take away your freedom to share and change the works. By contrast, the GNU General Public License is intended to guarantee your freedom to share and change all versions of a program--to make sure it remains free software for all its users. We, the Free Software Foundation, use the GNU General Public License for most of our software; it applies also to any other work released this way by its authors. You can apply it to your programs, too.

When we speak of free software, we are referring to freedom, not price. Our General Public Licenses are designed to make sure that you have the freedom to distribute copies of free software (and charge for them if you wish), that you receive source code or can get it if you want it, that you can change the software or use pieces of it in new free programs, and that you know you can do these things.

To protect your rights, we need to prevent others from denying you these rights or asking you to surrender the rights. Therefore, you have certain responsibilities if you distribute copies of the software, or if you modify it: responsibilities to respect the freedom of others.

For example, if you distribute copies of such a program, whether gratis or for a fee, you must pass on to the recipients the same freedoms that you received. You must make sure that they, too, receive or can get the source code. And you must show them these terms so they know their rights.

Developers that use the GNU GPL protect your rights with two steps: (1) assert copyright on the software, and (2) offer you this License giving you legal permission to copy, distribute and/or modify it.

For the developers' and authors' protection, the GPL clearly explains that there is no warranty for this free software. For both users' and authors' sake, the GPL requires that modified versions be marked as changed, so that their problems will not be attributed erroneously to authors of previous versions.

Some devices are designed to deny users access to install or run modified versions of the software inside them, although the manufacturer can do so. This is fundamentally incompatible with the aim of protecting users' freedom to change the software. The systematic pattern of such abuse occurs in the area of products for individuals to use, which is precisely where it is most unacceptable. Therefore, we have designed this version of the GPL to prohibit the practice for those products. If such problems arise substantially in other domains, we stand ready to extend this provision to those domains in future versions of the GPL, as needed to protect the freedom of users.

Finally, every program is threatened constantly by software patents. States should not allow patents to restrict development and use of software on general-purpose computers, but in those that do, we wish to avoid the special danger that patents applied to a free program could make it effectively proprietary. To prevent this, the GPL assures that patents cannot be used to render the program non-free.

The precise terms and conditions for copying, distribution and modification follow.

TERMS AND CONDITIONS

0. Definitions.

“This License” refers to version 3 of the GNU General Public License.

“Copyright” also means copyright-like laws that apply to other kinds of works, such as semiconductor masks.

“The Program” refers to any copyrightable work licensed under this License. Each licensee is addressed as “you”. “Licensees” and “recipients” may be individuals or organizations.

To “modify” a work means to copy from or adapt all or part of the work in a fashion requiring copyright permission, other than the making of an exact copy. The resulting work is called a “modified version” of the earlier work or a work “based on” the earlier work.

A “covered work” means either the unmodified Program or a work based on the Program.

To “propagate” a work means to do anything with it that, without permission, would make you directly or secondarily liable for infringement under applicable copyright law, except executing it on a computer or modifying a private copy. Propagation includes copying, distribution (with or without modification), making available to the public, and in some countries other activities as well.

To “convey” a work means any kind of propagation that enables other parties to make or receive copies. Mere interaction with a user through a computer network, with no transfer of a copy, is not conveying.

An interactive user interface displays “Appropriate Legal Notices” to the extent that it includes a convenient and prominently visible feature that (1) displays an appropriate copyright notice, and (2) tells the user that there is no warranty for the work (except to the extent that warranties are provided), that licensees may convey the work under this License, and how to view a copy of this License. If the interface presents a list of user commands or options, such as a menu, a prominent item in the list meets this criterion.

1. Source Code.
The “source code” for a work means the preferred form of the work for making modifications to it. “Object code” means any non-source form of a work.

A “Standard Interface” means an interface that either is an official standard defined by a recognized standards body, or, in the case of interfaces specified for a particular programming language, one that is widely used among developers working in that language.

The “System Libraries” of an executable work include anything, other than the work as a whole, that (a) is included in the normal form of packaging a Major Component, but which is not part of that Major Component, and (b) serves only to enable use of the work with that Major Component, or to implement a Standard Interface for which an implementation is available to the public in source code form. A “Major Component”, in this context, means a major essential component (kernel, window system, and so on) of the specific operating system (if any) on which the executable work runs, or a compiler used to produce the work, or an object code interpreter used to run it.

The “Corresponding Source” for a work in object code form means all the source code needed to generate, install, and (for an executable work) run the object code and to modify the work, including scripts to control those activities. However, it does not include the work's System Libraries, or general-purpose tools or generally available free programs which are used unmodified in performing those activities but which are not part of the work. For example, Corresponding Source includes interface definition files associated with source files for the work, and the source code for shared libraries and dynamically linked subprograms that the work is specifically designed to require, such as by intimate data communication or control flow between those subprograms and other parts of the work.

The Corresponding Source need not include anything that users can regenerate automatically from other parts of the Corresponding Source.

The Corresponding Source for a work in source code form is that same work.

2. Basic Permissions.
All rights granted under this License are granted for the term of copyright on the Program, and are irrevocable provided the stated conditions are met. This License explicitly affirms your unlimited permission to run the unmodified Program. The output from running a covered work is covered by this License only if the output, given its content, constitutes a covered work. This License acknowledges your rights of fair use or other equivalent, as provided by copyright law.

You may make, run and propagate covered works that you do not convey, without conditions so long as your license otherwise remains in force. You may convey covered works to others for the sole purpose of having them make modifications exclusively for you, or provide you with facilities for running those works, provided that you comply with the terms of this License in conveying all material for which you do not control copyright. Those thus making or running the covered works for you must do so exclusively on your behalf, under your direction and control, on terms that prohibit them from making any copies of your copyrighted material outside their relationship with you.

Conveying under any other circumstances is permitted solely under the conditions stated below. Sublicensing is not allowed; section 10 makes it unnecessary.

3. Protecting Users' Legal Rights From Anti-Circumvention Law.
No covered work shall be deemed part of an effective technological measure under any applicable law fulfilling obligations under article 11 of the WIPO copyright treaty adopted on 20 December 1996, or similar laws prohibiting or restricting circumvention of such measures.

When you convey a covered work, you waive any legal power to forbid circumvention of technological measures to the extent such circumvention is effected by exercising rights under this License with respect to the covered work, and you disclaim any intention to limit operation or modification of the work as a means of enforcing, against the work's users, your or third parties' legal rights to forbid circumvention of technological measures.

4. Conveying Verbatim Copies.
You may convey verbatim copies of the Program's source code as you receive it, in any medium, provided that you conspicuously and appropriately publish on each copy an appropriate copyright notice; keep intact all notices stating that this License and any non-permissive terms added in accord with section 7 apply to the code; keep intact all notices of the absence of any warranty; and give all recipients a copy of this License along with the Program.

You may charge any price or no price for each copy that you convey, and you may offer support or warranty protection for a fee.

5. Conveying Modified Source Versions.
You may convey a work based on the Program, or the modifications to produce it from the Program, in the form of source code under the terms of section 4, provided that you also meet all of these conditions:

     a) The work must carry prominent notices stating that you modified it, and giving a relevant date.

     b) The work must carry prominent notices stating that it is released under this License and any conditions added under section 7. This requirement modifies the requirement in section 4 to “keep intact all notices”.

     c) You must license the entire work, as a whole, under this License to anyone who comes into possession of a copy. This License will therefore apply, along with any applicable section 7 additional terms, to the whole of the work, and all its parts, regardless of how they are packaged. This License gives no permission to license the work in any other way, but it does not invalidate such permission if you have separately received it.

     d) If the work has interactive user interfaces, each must display Appropriate Legal Notices; however, if the Program has interactive interfaces that do not display Appropriate Legal Notices, your work need not make them do so.

A compilation of a covered work with other separate and independent works, which are not by their nature extensions of the covered work, and which are not combined with it such as to form a larger program, in or on a volume of a storage or distribution medium, is called an “aggregate” if the compilation and its resulting copyright are not used to limit the access or legal rights of the compilation's users beyond what the individual works permit. Inclusion of a covered work in an aggregate does not cause this License to apply to the other parts of the aggregate.

6. Conveying Non-Source Forms.
You may convey a covered work in object code form under the terms of sections 4 and 5, provided that you also convey the machine-readable Corresponding Source under the terms of this License, in one of these ways:

     a) Convey the object code in, or embodied in, a physical product (including a physical distribution medium), accompanied by the Corresponding Source fixed on a durable physical medium customarily used for software interchange.

     b) Convey the object code in, or embodied in, a physical product (including a physical distribution medium), accompanied by a written offer, valid for at least three years and valid for as long as you offer spare parts or customer support for that product model, to give anyone who possesses the object code either (1) a copy of the Corresponding Source for all the software in the product that is covered by this License, on a durable physical medium customarily used for software interchange, for a price no more than your reasonable cost of physically performing this conveying of source, or (2) access to copy the Corresponding Source from a network server at no charge.

     c) Convey individual copies of the object code with a copy of the written offer to provide the Corresponding Source. This alternative is allowed only occasionally and noncommercially, and only if you received the object code with such an offer, in accord with subsection 6b.

     d) Convey the object code by offering access from a designated place (gratis or for a charge), and offer equivalent access to the Corresponding Source in the same way through the same place at no further charge. You need not require recipients to copy the Corresponding Source along with the object code. If the place to copy the object code is a network server, the Corresponding Source may be on a different server (operated by you or a third party) that supports equivalent copying facilities, provided you maintain clear directions next to the object code saying where to find the Corresponding Source. Regardless of what server hosts the Corresponding Source, you remain obligated to ensure that it is available for as long as needed to satisfy these requirements.

     e) Convey the object code using peer-to-peer transmission, provided you inform other peers where the object code and Corresponding Source of the work are being offered to the general public at no charge under subsection 6d.

A separable portion of the object code, whose source code is excluded from the Corresponding Source as a System Library, need not be included in conveying the object code work.

A “User Product” is either (1) a “consumer product”, which means any tangible personal property which is normally used for personal, family, or household purposes, or (2) anything designed or sold for incorporation into a dwelling. In determining whether a product is a consumer product, doubtful cases shall be resolved in favor of coverage. For a particular product received by a particular user, “normally used” refers to a typical or common use of that class of product, regardless of the status of the particular user or of the way in which the particular user actually uses, or expects or is expected to use, the product. A product is a consumer product regardless of whether the product has substantial commercial, industrial or non-consumer uses, unless such uses represent the only significant mode of use of the product.

“Installation Information” for a User Product means any methods, procedures, authorization keys, or other information required to install and execute modified versions of a covered work in that User Product from a modified version of its Corresponding Source. The information must suffice to ensure that the continued functioning of the modified object code is in no case prevented or interfered with solely because modification has been made.

If you convey an object code work under this section in, or with, or specifically for use in, a User Product, and the conveying occurs as part of a transaction in which the right of possession and use of the User Product is transferred to the recipient in perpetuity or for a fixed term (regardless of how the transaction is characterized), the Corresponding Source conveyed under this section must be accompanied by the Installation Information. But this requirement does not apply if neither you nor any third party retains the ability to install modified object code on the User Product (for example, the work has been installed in ROM).

The requirement to provide Installation Information does not include a requirement to continue to provide support service, warranty, or updates for a work that has been modified or installed by the recipient, or for the User Product in which it has been modified or installed. Access to a network may be denied when the modification itself materially and adversely affects the operation of the network or violates the rules and protocols for communication across the network.

Corresponding Source conveyed, and Installation Information provided, in accord with this section must be in a format that is publicly documented (and with an implementation available to the public in source code form), and must require no special password or key for unpacking, reading or copying.

7. Additional Terms.
“Additional permissions” are terms that supplement the terms of this License by making exceptions from one or more of its conditions. Additional permissions that are applicable to the entire Program shall be treated as though they were included in this License, to the extent that they are valid under applicable law. If additional permissions apply only to part of the Program, that part may be used separately under those permissions, but the entire Program remains governed by this License without regard to the additional permissions.

When you convey a copy of a covered work, you may at your option remove any additional permissions from that copy, or from any part of it. (Additional permissions may be written to require their own removal in certain cases when you modify the work.) You may place additional permissions on material, added by you to a covered work, for which you have or can give appropriate copyright permission.

Notwithstanding any other provision of this License, for material you add to a covered work, you may (if authorized by the copyright holders of that material) supplement the terms of this License with terms:

     a) Disclaiming warranty or limiting liability differently from the terms of sections 15 and 16 of this License; or

     b) Requiring preservation of specified reasonable legal notices or author attributions in that material or in the Appropriate Legal Notices displayed by works containing it; or

     c) Prohibiting misrepresentation of the origin of that material, or requiring that modified versions of such material be marked in reasonable ways as different from the original version; or

     d) Limiting the use for publicity purposes of names of licensors or authors of the material; or

     e) Declining to grant rights under trademark law for use of some trade names, trademarks, or service marks; or

     f) Requiring indemnification of licensors and authors of that material by anyone who conveys the material (or modified versions of it) with contractual assumptions of liability to the recipient, for any liability that these contractual assumptions directly impose on those licensors and authors.

All other non-permissive additional terms are considered “further restrictions” within the meaning of section 10. If the Program as you received it, or any part of it, contains a notice stating that it is governed by this License along with a term that is a further restriction, you may remove that term. If a license document contains a further restriction but permits relicensing or conveying under this License, you may add to a covered work material governed by the terms of that license document, provided that the further restriction does not survive such relicensing or conveying.

If you add terms to a covered work in accord with this section, you must place, in the relevant source files, a statement of the additional terms that apply to those files, or a notice indicating where to find the applicable terms.

Additional terms, permissive or non-permissive, may be stated in the form of a separately written license, or stated as exceptions; the above requirements apply either way.

8. Termination.
You may not propagate or modify a covered work except as expressly provided under this License. Any attempt otherwise to propagate or modify it is void, and will automatically terminate your rights under this License (including any patent licenses granted under the third paragraph of section 11).

However, if you cease all violation of this License, then your license from a particular copyright holder is reinstated (a) provisionally, unless and until the copyright holder explicitly and finally terminates your license, and (b) permanently, if the copyright holder fails to notify you of the violation by some reasonable means prior to 60 days after the cessation.

Moreover, your license from a particular copyright holder is reinstated permanently if the copyright holder notifies you of the violation by some reasonable means, this is the first time you have received notice of violation of this License (for any work) from that copyright holder, and you cure the violation prior to 30 days after your receipt of the notice.

Termination of your rights under this section does not terminate the licenses of parties who have received copies or rights from you under this License. If your rights have been terminated and not permanently reinstated, you do not qualify to receive new licenses for the same material under section 10.

9. Acceptance Not Required for Having Copies.
You are not required to accept this License in order to receive or run a copy of the Program. Ancillary propagation of a covered work occurring solely as a consequence of using peer-to-peer transmission to receive a copy likewise does not require acceptance. However, nothing other than this License grants you permission to propagate or modify any covered work. These actions infringe copyright if you do not accept this License. Therefore, by modifying or propagating a covered work, you indicate your acceptance of this License to do so.

10. Automatic Licensing of Downstream Recipients.
Each time you convey a covered work, the recipient automatically receives a license from the original licensors, to run, modify and propagate that work, subject to this License. You are not responsible for enforcing compliance by third parties with this License.

An “entity transaction” is a transaction transferring control of an organization, or substantially all assets of one, or subdividing an organization, or merging organizations. If propagation of a covered work results from an entity transaction, each party to that transaction who receives a copy of the work also receives whatever licenses to the work the party's predecessor in interest had or could give under the previous paragraph, plus a right to possession of the Corresponding Source of the work from the predecessor in interest, if the predecessor has it or can get it with reasonable efforts.

You may not impose any further restrictions on the exercise of the rights granted or affirmed under this License. For example, you may not impose a license fee, royalty, or other charge for exercise of rights granted under this License, and you may not initiate litigation (including a cross-claim or counterclaim in a lawsuit) alleging that any patent claim is infringed by making, using, selling, offering for sale, or importing the Program or any portion of it.

11. Patents.
A “contributor” is a copyright holder who authorizes use under this License of the Program or a work on which the Program is based. The work thus licensed is called the contributor's “contributor version”.

A contributor's “essential patent claims” are all patent claims owned or controlled by the contributor, whether already acquired or hereafter acquired, that would be infringed by some manner, permitted by this License, of making, using, or selling its contributor version, but do not include claims that would be infringed only as a consequence of further modification of the contributor version. For purposes of this definition, “control” includes the right to grant patent sublicenses in a manner consistent with the requirements of this License.

Each contributor grants you a non-exclusive, worldwide, royalty-free patent license under the contributor's essential patent claims, to make, use, sell, offer for sale, import and otherwise run, modify and propagate the contents of its contributor version.

In the following three paragraphs, a “patent license” is any express agreement or commitment, however denominated, not to enforce a patent (such as an express permission to practice a patent or covenant not to sue for patent infringement). To “grant” such a patent license to a party means to make such an agreement or commitment not to enforce a patent against the party.

If you convey a covered work, knowingly relying on a patent license, and the Corresponding Source of the work is not available for anyone to copy, free of charge and under the terms of this License, through a publicly available network server or other readily accessible means, then you must either (1) cause the Corresponding Source to be so available, or (2) arrange to deprive yourself of the benefit of the patent license for this particular work, or (3) arrange, in a manner consistent with the requirements of this License, to extend the patent license to downstream recipients. “Knowingly relying” means you have actual knowledge that, but for the patent license, your conveying the covered work in a country, or your recipient's use of the covered work in a country, would infringe one or more identifiable patents in that country that you have reason to believe are valid.

If, pursuant to or in connection with a single transaction or arrangement, you convey, or propagate by procuring conveyance of, a covered work, and grant a patent license to some of the parties receiving the covered work authorizing them to use, propagate, modify or convey a specific copy of the covered work, then the patent license you grant is automatically extended to all recipients of the covered work and works based on it.

A patent license is “discriminatory” if it does not include within the scope of its coverage, prohibits the exercise of, or is conditioned on the non-exercise of one or more of the rights that are specifically granted under this License. You may not convey a covered work if you are a party to an arrangement with a third party that is in the business of distributing software, under which you make payment to the third party based on the extent of your activity of conveying the work, and under which the third party grants, to any of the parties who would receive the covered work from you, a discriminatory patent license (a) in connection with copies of the covered work conveyed by you (or copies made from those copies), or (b) primarily for and in connection with specific products or compilations that contain the covered work, unless you entered into that arrangement, or that patent license was granted, prior to 28 March 2007.

Nothing in this License shall be construed as excluding or limiting any implied license or other defenses to infringement that may otherwise be available to you under applicable patent law.

12. No Surrender of Others' Freedom.
If conditions are imposed on you (whether by court order, agreement or otherwise) that contradict the conditions of this License, they do not excuse you from the conditions of this License. If you cannot convey a covered work so as to satisfy simultaneously your obligations under this License and any other pertinent obligations, then as a consequence you may not convey it at all. For example, if you agree to terms that obligate you to collect a royalty for further conveying from those to whom you convey the Program, the only way you could satisfy both those terms and this License would be to refrain entirely from conveying the Program.

13. Use with the GNU Affero General Public License.
Notwithstanding any other provision of this License, you have permission to link or combine any covered work with a work licensed under version 3 of the GNU Affero General Public License into a single combined work, and to convey the resulting work. The terms of this License will continue to apply to the part which is the covered work, but the special requirements of the GNU Affero General Public License, section 13, concerning interaction through a network will apply to the combination as such.

14. Revised Versions of this License.
The Free Software Foundation may publish revised and/or new versions of the GNU General Public License from time to time. Such new versions will be similar in spirit to the present version, but may differ in detail to address new problems or concerns.

Each version is given a distinguishing version number. If the Program specifies that a certain numbered version of the GNU General Public License “or any later version” applies to it, you have the option of following the terms and conditions either of that numbered version or of any later version published by the Free Software Foundation. If the Program does not specify a version number of the GNU General Public License, you may choose any version ever published by the Free Software Foundation.

If the Program specifies that a proxy can decide which future versions of the GNU General Public License can be used, that proxy's public statement of acceptance of a version permanently authorizes you to choose that version for the Program.

Later license versions may give you additional or different permissions. However, no additional obligations are imposed on any author or copyright holder as a result of your choosing to follow a later version.

15. Disclaimer of Warranty.
THERE IS NO WARRANTY FOR THE PROGRAM, TO THE EXTENT PERMITTED BY APPLICABLE LAW. EXCEPT WHEN OTHERWISE STATED IN WRITING THE COPYRIGHT HOLDERS AND/OR OTHER PARTIES PROVIDE THE PROGRAM “AS IS” WITHOUT WARRANTY OF ANY KIND, EITHER EXPRESSED OR IMPLIED, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE. THE ENTIRE RISK AS TO THE QUALITY AND PERFORMANCE OF THE PROGRAM IS WITH YOU. SHOULD THE PROGRAM PROVE DEFECTIVE, YOU ASSUME THE COST OF ALL NECESSARY SERVICING, REPAIR OR CORRECTION.

16. Limitation of Liability.
IN NO EVENT UNLESS REQUIRED BY APPLICABLE LAW OR AGREED TO IN WRITING WILL ANY COPYRIGHT HOLDER, OR ANY OTHER PARTY WHO MODIFIES AND/OR CONVEYS THE PROGRAM AS PERMITTED ABOVE, BE LIABLE TO YOU FOR DAMAGES, INCLUDING ANY GENERAL, SPECIAL, INCIDENTAL OR CONSEQUENTIAL DAMAGES ARISING OUT OF THE USE OR INABILITY TO USE THE PROGRAM (INCLUDING BUT NOT LIMITED TO LOSS OF DATA OR DATA BEING RENDERED INACCURATE OR LOSSES SUSTAINED BY YOU OR THIRD PARTIES OR A FAILURE OF THE PROGRAM TO OPERATE WITH ANY OTHER PROGRAMS), EVEN IF SUCH HOLDER OR OTHER PARTY HAS BEEN ADVISED OF THE POSSIBILITY OF SUCH DAMAGES.

17. Interpretation of Sections 15 and 16.
If the disclaimer of warranty and limitation of liability provided above cannot be given local legal effect according to their terms, reviewing courts shall apply local law that most closely approximates an absolute waiver of all civil liability in connection with the Program, unless a warranty or assumption of liability accompanies a copy of the Program in return for a fee.

END OF TERMS AND CONDITIONS

How to Apply These Terms to Your New Programs

If you develop a new program, and you want it to be of the greatest possible use to the public, the best way to achieve this is to make it free software which everyone can redistribute and change under these terms.

To do so, attach the following notices to the program. It is safest to attach them to the start of each source file to most effectively state the exclusion of warranty; and each file should have at least the “copyright” line and a pointer to where the full notice is found.

     <one line to give the program's name and a brief idea of what it does.>
     Copyright (C) <year>  <name of author>

     This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

     This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.

     You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.

Also add information on how to contact you by electronic and paper mail.

If the program does terminal interaction, make it output a short notice like this when it starts in an interactive mode:

     <program>  Copyright (C) <year>  <name of author>
     This program comes with ABSOLUTELY NO WARRANTY; for details type `show w'.
     This is free software, and you are welcome to redistribute it under certain conditions; type `show c' for details.

The hypothetical commands `show w' and `show c' should show the appropriate parts of the General Public License. Of course, your program's commands might be different; for a GUI interface, you would use an “about box”.

You should also get your employer (if you work as a programmer) or school, if any, to sign a “copyright disclaimer” for the program, if necessary. For more information on this, and how to apply and follow the GNU GPL, see <https://www.gnu.org/licenses/>.

The GNU General Public License does not permit incorporating your program into proprietary programs. If your program is a subroutine library, you may consider it more useful to permit linking proprietary applications with the library. If this is what you want to do, use the GNU Lesser General Public License instead of this License. But first, please read <https://www.gnu.org/philosophy/why-not-lgpl.html>.
```

### `LICENSES/Apache-2.0.txt`

```text

                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity. For the purposes of this definition,
      "control" means (i) the power, direct or indirect, to cause the
      direction or management of such entity, whether by contract or
      otherwise, or (ii) ownership of fifty percent (50%) or more of the
      outstanding shares, or (iii) beneficial ownership of such entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work
      (an example is provided in the Appendix below).

      "Derivative Works" shall mean any work, whether in Source or Object
      form, that is based on (or derived from) the Work and for which the
      editorial revisions, annotations, elaborations, or other modifications
      represent, as a whole, an original work of authorship. For the purposes
      of this License, Derivative Works shall not include works that remain
      separable from, or merely link (or bind by name) to the interfaces of,
      the Work and Derivative Works thereof.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner
      or by an individual or Legal Entity authorized to submit on behalf of
      the copyright owner. For the purposes of this definition, "submitted"
      means any form of electronic, verbal, or written communication sent
      to the Licensor or its representatives, including but not limited to
      communication on electronic mailing lists, source code control systems,
      and issue tracking systems that are managed by, or on behalf of, the
      Licensor for the purpose of discussing and improving the Work, but
      excluding communication that is conspicuously marked or otherwise
      designated in writing by the copyright owner as "Not a Contribution."

      "Contributor" shall mean Licensor and any individual or Legal Entity
      on behalf of whom a Contribution has been received by Licensor and
      subsequently incorporated within the Work.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      (except as stated in this section) patent license to make, have made,
      use, offer to sell, sell, import, and otherwise transfer the Work,
      where such license applies only to those patent claims licensable
      by such Contributor that are necessarily infringed by their
      Contribution(s) alone or by combination of their Contribution(s)
      with the Work to which such Contribution(s) was submitted. If You
      institute patent litigation against any entity (including a
      cross-claim or counterclaim in a lawsuit) alleging that the Work
      or a Contribution incorporated within the Work constitutes direct
      or contributory patent infringement, then any patent licenses
      granted to You under this License for that Work shall terminate
      as of the date such litigation is filed.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      meet the following conditions:

      (a) You must give any other recipients of the Work or
          Derivative Works a copy of this License; and

      (b) You must cause any modified files to carry prominent notices
          stating that You changed the files; and

      (c) You must retain, in the Source form of any Derivative Works
          that You distribute, all copyright, patent, trademark, and
          attribution notices from the Source form of the Work,
          excluding those notices that do not pertain to any part of
          the Derivative Works; and

      (d) If the Work includes a "NOTICE" text file as part of its
          distribution, then any Derivative Works that You distribute must
          include a readable copy of the attribution notices contained
          within such NOTICE file, excluding those notices that do not
          pertain to any part of the Derivative Works, in at least one
          of the following places: within a NOTICE text file distributed
          as part of the Derivative Works; within the Source form or
          documentation, if provided along with the Derivative Works; or,
          within a display generated by the Derivative Works, if and
          wherever such third-party notices normally appear. The contents
          of the NOTICE file are for informational purposes only and
          do not modify the License. You may add Your own attribution
          notices within Derivative Works that You distribute, alongside
          or as an addendum to the NOTICE text from the Work, provided
          that such additional attribution notices cannot be construed
          as modifying the License.

      You may add Your own copyright statement to Your modifications and
      may provide additional or different license terms and conditions
      for use, reproduction, or distribution of Your modifications, or
      for any such Derivative Works as a whole, provided Your use,
      reproduction, and distribution of the Work otherwise complies with
      the conditions stated in this License.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be under the terms and conditions of
      this License, without any additional terms or conditions.
      Notwithstanding the above, nothing herein shall supersede or modify
      the terms of any separate license agreement you may have executed
      with Licensor regarding such Contributions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service marks, or product names of the Licensor,
      except as required for reasonable and customary use in describing the
      origin of the Work and reproducing the content of the NOTICE file.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work (and each
      Contributor provides its Contributions) on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE. You are solely responsible for determining the
      appropriateness of using or redistributing the Work and assume any
      risks associated with Your exercise of permissions under this License.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law (such as deliberate and grossly
      negligent acts) or agreed to in writing, shall any Contributor be
      liable to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the
      Work (including but not limited to damages for loss of goodwill,
      work stoppage, computer failure or malfunction, or any and all
      other commercial damages or losses), even if such Contributor
      has been advised of the possibility of such damages.

   9. Accepting Warranty or Additional Liability. While redistributing
      the Work or Derivative Works thereof, You may choose to offer,
      and charge a fee for, acceptance of support, warranty, indemnity,
      or other liability obligations and/or rights consistent with this
      License. However, in accepting such obligations, You may act only
      on Your own behalf and on Your sole responsibility, not on behalf
      of any other Contributor, and only if You agree to indemnify,
      defend, and hold each Contributor harmless for any liability
      incurred by, or claims asserted against, such Contributor by reason
      of your accepting any such warranty or additional liability.

   END OF TERMS AND CONDITIONS
```

### `README.md`

````markdown
# PLACEHOLDER_APP_NAME

GPL-3.0-only lisanslı, tamamen native Android müzik istemcisi için boş proje
iskeleti. Kotlin, Jetpack Compose ve Material 3 kullanır. Bu aşamada iş mantığı,
ağ isteği, giriş akışı, şifreleme veya oynatma uygulanmamıştır.

Bu proje Google/YouTube ile bağlantılı değildir.

## Gereksinimler

- JDK 17 ve JAVA_HOME.
- Android Studio veya Android SDK command-line tools.
- Katalogdaki compileSdk/compileSdkMinor değerlerine karşılık gelen SDK Platform
  (mevcut seçim android-37.0), SDK Build Tools ve platform-tools.
- Bağımlılıkları indirmek için internet erişimi.

SDK yolunu ANDROID_HOME ortam değişkeni veya izlenmeyen local.properties içindeki
sdk.dir ile tanımlayın. Windows yollarında ters eğik çizgileri kaçırın veya `/`
kullanın. SDK Manager üzerinden gerekli lisansları kabul edin.

## Derleme

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat :core:innertube:build
```

Linux/macOS:

```bash
chmod +x gradlew
./gradlew assembleDebug
./gradlew :core:innertube:build
```

İkinci komut Android SDK olmadan çalışacak şekilde yalnızca JVM modüllerini seçer.
Birden fazla görev verilirse hepsinin tam `:core:common:`, `:core:model:` veya
`:core:innertube:` yoluyla belirtilmesi gerekir. Genel `build`/`assembleDebug`
komutları ve IDE senkronizasyonu tüm Android modüllerini içerir. Gerekirse açıkça
`-PjvmOnly=true` kullanılabilir; bu modda Android görevleri bulunmaz.

Debug APK'ları app/build/outputs/apk/debug altında oluşturulur. arm64-v8a,
armeabi-v7a, x86_64 ve universal APK yapılandırılmıştır. Release küçültme açıktır;
imzalama anahtarları bu iskelete dahil değildir.

## Modüller

- app: Application, Activity, boş navigation host ve DI kökü.
- core/common, core/model, core/innertube: Android SDK kullanmayan JVM modülleri.
- Diğer core modülleri: ağ/oturum/depolama/veritabanı/medya/UI sınırları.
- feature/home, search, library, player, auth, settings: boş ekran/route/ViewModel.
- build-logic/convention: yedi Android convention plugin'i.
- build-logic/jvm-convention: app.jvm.library; Android eklentisi çözümlemez.

Feature modülleri birbirine bağlı değildir. InnerTube katmanı Hilt bilmez;
DI bağlantısı için core/network/di/NetworkModule ayrılmıştır. Room schema export
yolu core/database/schemas'dır; henüz veritabanı şeması yoktur.

## Kimlik ve sürümler

applicationId ve tüm Android namespace kökleri gradle.properties içindeki tek
app.namespace özelliğinden gelir. Uygulama adı yalnızca app_name string kaynağındadır.
Namespace değişikliği Kotlin paketlerini otomatik yeniden yazmaz. Kaynak paketleri
de değiştirilecekse IDE'nin Rename Package refactor işlemiyle paketleri ve manifestteki
tam sınıf adlarını birlikte güncelleyin. Tam sınıf adları sayesinde yalnızca
applicationId/namespace değiştirmek mevcut sınıf çözümlemesini bozmaz.

Tüm bağımlılık/plugin sürümleri gradle/libs.versions.toml içindedir. Wrapper'ın
bootstrap properties dosyası zorunlu dağıtım URL'sini ve checksum'u içerir;
Gradle sürümünü katalogdan değiştirdikten sonra `./gradlew wrapper` çalıştırın
ve yeni dağıtımın distributionSha256Sum değerini resmî kaynaktan güncelleyin.
Gradle'ın yerleşik kotlin-dsl eklentisi Wrapper'ın gömülü sürümünü kullanır.

[Sürüm kaynakları](docs/versions.md) ve [gerçek doğrulama sonuçları](docs/verification.md)
ayrı kaydedilir. Sürümün yayımlanmış olması, tüm araç birleşiminin derlendiği
anlamına gelmez. VERIFY işaretleri kontrol edilmeden sürüm uyumu varsayılmamalıdır.

## Bilerek ertelenenler

InnerTube uç noktaları/hostlar, SAPISIDHASH üretimi, stream cipher, çerez yakalama,
oturum yönetimi, Tink anahtarları ve şifreli serializer, Room entity/DAO, repository
uygulamaları, oynatıcı/cache kurulumu, gerçek ekranlar, feature navigation bağlantıları,
WorkManager işleri ve baselineprofile modülü sonraki görevlerdir. Baseline Profile
eklenti alias'ı katalogda hazırdır; modül oluşturulmamıştır.

Ktor logging ve Compose tooling yalnızca debug bağımlılıklarıdır. Brotli artifacti
eklenmiştir, fakat istemciye kurulumu henüz yapılmamıştır. Kitaplıkların consumer
R8 kuralları korunur; ileride gerçek özellikler eklendiğinde release APK ayrıca
çalıştırılarak doğrulanmalıdır. F-Droid dağıtımı için bağımlılık/lisans incelemesi,
imzalama ve tekrarlanabilirlik kontrolleri ayrıca yapılmalıdır.
````

### `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PLACEHOLDER_APP_NAME"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

val requestedTasks = gradle.startParameter.taskNames
val scopedJvmTasks = requestedTasks.isNotEmpty() && requestedTasks.all {
    it.matches(Regex(":core:(common|model|innertube):[^:]+"))
}
val jvmOnly =
    providers.gradleProperty("jvmOnly").map(String::toBoolean).getOrElse(false) || scopedJvmTasks
// Included-build settings use this flag without depending on the Android SDK.
gradle.extra["scaffoldJvmOnly"] = jvmOnly
includeBuild("build-logic")

include(":core:common", ":core:model", ":core:innertube")
if (!jvmOnly) {
    include(":app")
    include(":core:network", ":core:auth", ":core:datastore", ":core:database")
    include(":core:data", ":core:media", ":core:designsystem", ":core:ui")
    include(":feature:home", ":feature:search", ":feature:library")
    include(":feature:player", ":feature:auth", ":feature:settings")
}
```

### `THIRD_PARTY_NOTICES.md`

```markdown
# Third-party infrastructure

Project-owned source code is licensed under GPL-3.0-only; see LICENSE.

The Gradle Wrapper scripts and gradle/wrapper/gradle-wrapper.jar are unmodified
Gradle infrastructure from the official Gradle release repository:
https://github.com/gradle/gradle

They retain their upstream Apache License 2.0 notices and are distributed under
that license; the full text is included in LICENSES/Apache-2.0.txt.

The wrapper JAR SHA-256 was checked against the official Gradle versions service.
The full GPL license text was obtained from the SPDX license-list-data project:
https://github.com/spdx/license-list-data/blob/main/text/GPL-3.0-only.txt

Dependencies are resolved from official repositories and keep their own licenses.
Downloaded build tools and temporary verification files under .scaffold are not
part of the application or source delivery. No application code was copied from
other music clients.
```

## 3. Doğrulama

# DoÄŸrulama

Kontrol tarihi: 2026-11-01. Bu kayÄ±t yalnÄ±zca gerÃ§ekten Ã§alÄ±ÅŸtÄ±rÄ±lan kontrolleri
baÅŸarÄ±lÄ± olarak belirtir. BoÅŸ sÄ±nÄ±flara davranÄ±ÅŸ testi eklenmemiÅŸtir.

## SonuÃ§lar

| Kontrol | SonuÃ§ |
|---|---|
| Gradle Wrapper JAR SHA-256 | ResmÃ® versions/current deÄŸeriyle eÅŸleÅŸti |
| JDK 17 arÅŸiv SHA-256 | SaÄŸlayÄ±cÄ±nÄ±n metadata deÄŸeriyle eÅŸleÅŸti |
| 48 doÄŸrudan sÃ¼rÃ¼mlÃ¼ dependency POM'u | ResmÃ® depolarda bulundu |
| 8 sÃ¼rÃ¼msÃ¼z dependency alias'Ä± | Compose/OkHttp BOM yÃ¶netiminde |
| TOML ve 17 manifest/resource XML dosyasÄ± | AyrÄ±ÅŸtÄ±rÄ±ldÄ± |
| 18 Ã¼rÃ¼n modÃ¼lÃ¼, baÄŸÄ±mlÄ±lÄ±k yÃ¶nleri | DÃ¶ngÃ¼ ve feature-to-feature kenarÄ± yok |
| common/model/innertube JVM sÄ±nÄ±rlarÄ± | Android import/manifest/Android plugin yok |
| ÃœrÃ¼n kaynaklarÄ± | Java dosyasÄ± ve yasak marka adÄ± yok |
| SDK olmadan :core:innertube:build | BUILD SUCCESSFUL; son komut 19 saniye, 13 gÃ¶rev; test gÃ¶revi NO-SOURCE |
| TÃ¼m modÃ¼llerde ktlintFormat | BUILD SUCCESSFUL; 103 gÃ¶rev |
| Android assembleDebug | BUILD SUCCESSFUL; son sade komut 3 saniye, 500 gÃ¶rev up-to-date, configuration cache yeniden kullanÄ±ldÄ± |
| Release APK ve cihaz/emÃ¼latÃ¶r testi | Ã‡alÄ±ÅŸtÄ±rÄ±lmadÄ±, doÄŸrulanmadÄ± |

SDK'sÄ±z komutta ANDROID_HOME ve ANDROID_SDK_ROOT ortam deÄŸiÅŸkenleri kaldÄ±rÄ±lmÄ±ÅŸ,
local.properties kullanÄ±lmamÄ±ÅŸ ve yalnÄ±zca JVM convention projesi yapÄ±landÄ±rÄ±lmÄ±ÅŸtÄ±r.
AraÃ§lar geÃ§ici .scaffold klasÃ¶rÃ¼nde tutulmuÅŸtur; uygulama kaynaklarÄ±na dahil deÄŸildir.

Ä°lk baÅŸarÄ±lÄ± Android derlemesi 6 dakika 25 saniyede 508 gÃ¶revle tamamlandÄ±
(419 Ã§alÄ±ÅŸtÄ±rÄ±ldÄ±, 79 cache, 10 up-to-date). BiÃ§imlendirme sonrasÄ± hiÃ§bir ek
Gradle seÃ§eneÄŸi olmadan `gradlew.bat assembleDebug` tekrar baÅŸarÄ±yla Ã§alÄ±ÅŸtÄ±.
Hilt ve Room'un KSP gÃ¶revleri gerÃ§ek derlemede Ã§alÄ±ÅŸtÄ±; bu sonuÃ§ boÅŸ iskeletin
derleme uyumunu doÄŸrular, gelecekteki uygulama davranÄ±ÅŸÄ±nÄ± doÄŸrulamaz.

OluÅŸan APK'lar:

- app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
- app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk
- app/build/outputs/apk/debug/app-x86_64-debug.apk
- app/build/outputs/apk/debug/app-universal-debug.apk

## assembleDebug Ã§alÄ±ÅŸtÄ±rma adÄ±mlarÄ±

1. JDK 17 kurun ve JAVA_HOME deÄŸerini bu JDK'ya yÃ¶nlendirin.
2. Android SDK Manager'da katalogdaki SDK Platform'u kurun. Åžu anki aÃ§Ä±k seÃ§im
   `platforms;android-37.0` paketidir. API 37 minor SDK'larÄ± iÃ§in gÃ¼ncel SDK Manager
   kullanÄ±n. AGP'nin gerektirdiÄŸi Build Tools ve platform-tools paketlerini kurun.
3. SDK lisanslarÄ±nÄ± SDK Manager Ã¼zerinden kabul edin.
4. ANDROID_HOME veya local.properties/sdk.dir ile SDK yolunu tanÄ±mlayÄ±n.
5. Proje kÃ¶kÃ¼nde Windows'ta `.\gradlew.bat assembleDebug`, Linux/macOS'ta
   `chmod +x gradlew` ardÄ±ndan `./gradlew assembleDebug` Ã§alÄ±ÅŸtÄ±rÄ±n.
6. SDK'sÄ±z JVM kontrolÃ¼ iÃ§in `./gradlew :core:innertube:build` Ã§alÄ±ÅŸtÄ±rÄ±n.

Bu oturumda aÄŸ el sÄ±kÄ±ÅŸmasÄ± beklemelerini sÄ±nÄ±rlamak iÃ§in Android denemesinde
`-Dorg.gradle.internal.http.connectionTimeout=10000`,
`-Dorg.gradle.internal.http.socketTimeout=15000` ve
`-Djava.net.preferIPv4Stack=true` komut seÃ§enekleri de kullanÄ±lmÄ±ÅŸtÄ±r.
Bunlar proje ayarlarÄ±na eklenmemiÅŸtir.

## VERIFY listesi

- compileSdk = 37: SDK artifacti yayÄ±mlanmÄ±ÅŸ; en gÃ¼ncel kararlÄ± OS/API hedefi
  iddiasÄ±, SDK kurulum sayfasÄ±ndaki Preview ifadesi nedeniyle kesinleÅŸtirilmedi.
- targetSdk = 37: aynÄ± kararlÄ± hedef teyidi gerekiyor.
- compileSdkMinor = 0: 37.0 paketi aÃ§Ä±kÃ§a seÃ§ildi; repository listesinde bulunan
  37.1/37.2 sÃ¼rÃ¼mlerinden hangisinin son kararlÄ± minor API olduÄŸu teyit edilmeli.

ÃœÃ§Ã¼ncÃ¼ taraf kÃ¼tÃ¼phane/plugin sÃ¼rÃ¼mleri tahmin edilmedi. Metadata ve kaynak
baÄŸlantÄ±larÄ± docs/versions.md iÃ§indedir. SÃ¼rÃ¼m yayÄ±mlanma kontrolÃ¼, tÃ¼m araÃ§
birleÅŸiminin derleme veya Ã§alÄ±ÅŸma zamanÄ± doÄŸrulamasÄ±nÄ±n yerine geÃ§mez.

## Bilerek ertelenenler

- InnerTube endpoint hostlarÄ± ve gerÃ§ek browse/search/next/player/queue istekleri.
- SAPISIDHASH, stream URL imza/n-param Ã§Ã¶zÃ¼mÃ¼ ve herhangi bir JS motoru.
- WebView giriÅŸ akÄ±ÅŸÄ±, CookieManager okuma ve oturum uygulamasÄ±.
- Tink anahtar yÃ¶netimi ve ÅŸifreli DataStore serializer'larÄ±.
- Room entity/DAO/gerÃ§ek veritabanÄ±, schema dosyalarÄ± ve repository uygulamalarÄ±.
- ExoPlayer, MediaSession, DataSource ve SimpleCache kurulumu.
- GerÃ§ek UI, feature navigation baÄŸlantÄ±larÄ± ve WorkManager iÅŸleri.
- baselineprofile modÃ¼lÃ¼, release imzalama ve daÄŸÄ±tÄ±m yapÄ±landÄ±rmasÄ±.

## Uygulama kararlarÄ± ve inceleme

BoÅŸ dizinde Git deposu bulunmadÄ±ÄŸÄ± iÃ§in verilen Ã§alÄ±ÅŸma kÃ¶kÃ¼ne yazÄ±ldÄ±; commit,
branch, push veya yayÄ±n yapÄ±lmadÄ±. Derleme ayarlarÄ± ve placeholder'lar iÃ§in
uygulamayÄ± tekrar eden birim testleri yerine gerÃ§ek Gradle ve yapÄ±sal kontroller
kullanÄ±ldÄ±. Kapsam dÄ±ÅŸÄ± iÅŸ mantÄ±ÄŸÄ± eklenmedi.

AGP built-in Kotlin ile KGP'nin ortak Ã¼st classloader'da bulunmasÄ± gerektiÄŸinden
Android kapsamÄ±na koÅŸullu AGP buildscript classpath'i eklendi. JVM kapsamÄ± bu
artifacti ve Android convention projesini yÃ¼klemez. Serialization ve ktlint'in
gÃ¶rebildiÄŸi KGP sÃ¼rÃ¼mÃ¼ kÃ¶k plugin alias'larÄ±yla katalogdan seÃ§ilir.

Zorunlu uppercase PLACEHOLDER paketi ve yorumdan oluÅŸan rezerv dosyalar iÃ§in
ktlint'in package-name ve no-empty-file kurallarÄ± yalnÄ±zca kaynak Kotlin
dosyalarÄ±nda devre dÄ±ÅŸÄ± bÄ±rakÄ±ldÄ±. DiÄŸer ktlint kurallarÄ± aÃ§Ä±ktÄ±r.

Ä°stenen app.namespace/applicationId kÃ¶kÃ¼ tek Gradle Ã¶zelliÄŸinden yÃ¶netilir.
Kotlin paketleri de deÄŸiÅŸtirilecekse IDE refactor iÅŸlemi gerekir; manifestteki
tam sÄ±nÄ±f adlarÄ± README'de aÃ§Ä±klanmÄ±ÅŸtÄ±r. Sadece kimlik deÄŸiÅŸikliÄŸi mevcut sÄ±nÄ±f
Ã§Ã¶zÃ¼mlemesini bozmaz.

BaÄŸÄ±msÄ±z salt-okunur inceleme Ã¶nemli bir yapÄ±sal sorun bulmadÄ±. AÃ§Ä±kÃ§a verilen
-PjvmOnly=true seÃ§eneÄŸinin karma gÃ¶rev isteÄŸine Ã¼stÃ¼n gelmesiyle ilgili belge
ifadesi dÃ¼zeltildi. ErtelenmiÅŸ inceleme bulgusu yoktur.
