import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import java.util.Properties

plugins {
    id("app.android.application.compose")
    id("app.android.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Signing material lives outside the checkout. CI can provide the same values as secrets.
val signingPropertiesPath = providers.environmentVariable("WETUBE_SIGNING_PROPERTIES")
    .orElse(providers.gradleProperty("wetube.signingProperties")).orNull
val defaultSigningFile = System.getenv("LOCALAPPDATA")?.let { file("$it/WeTube/Signing/release.properties") }
    ?: file("${System.getProperty("user.home")}/.config/wetube/release.properties")
val releaseSecrets = Properties().apply {
    val source = signingPropertiesPath?.let(::file) ?: defaultSigningFile
    if (source.isFile) source.inputStream().use(::load)
}
fun signingValue(name: String, environment: String): String = providers.environmentVariable(environment)
    .orElse(releaseSecrets.getProperty(name).orEmpty()).get()
val releaseStore = signingValue("storeFile", "WETUBE_KEYSTORE_FILE")
val releaseStorePassword = signingValue("storePassword", "WETUBE_KEYSTORE_PASSWORD")
val releaseAlias = signingValue("keyAlias", "WETUBE_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "WETUBE_KEY_PASSWORD")
val releaseSigningReady = listOf(releaseStore, releaseStorePassword, releaseAlias, releaseKeyPassword).all { it.isNotBlank() }
require(releaseSigningReady || listOf(releaseStore, releaseStorePassword, releaseAlias, releaseKeyPassword).all { it.isBlank() }) {
    "Release signing configuration is incomplete."
}

extensions.configure<ApplicationAndroidComponentsExtension> {
    onVariants(selector().withBuildType("release")) { variant -> variant.applicationId.set("dev.wetube.app") }
}

extensions.configure<ApplicationExtension> {
    val clientId = providers.environmentVariable("WETUBE_OAUTH_CLIENT_ID")
        .orElse(providers.gradleProperty("wetube.oauthClientId")).orElse("").get().trim()
    require(clientId.isEmpty() || clientId.matches(Regex("[A-Za-z0-9-]+\\.apps\\.googleusercontent\\.com"))) {
        "WETUBE_OAUTH_CLIENT_ID must be an Android OAuth client ID."
    }
    val callbackScheme = if (clientId.isEmpty()) "dev.wetube.oauth.disabled"
    else clientId.split('.').reversed().joinToString(".")
    defaultConfig {
        buildConfigField("String", "ACCOUNT_CLIENT_ID", "\"$clientId\"")
        buildConfigField("String", "ACCOUNT_CALLBACK_SCHEME", "\"$callbackScheme\"")
        manifestPlaceholders["accountCallbackScheme"] = callbackScheme
    }
    if (releaseSigningReady) {
        signingConfigs.create("distribution") {
            storeFile = file(releaseStore)
            storePassword = releaseStorePassword
            keyAlias = releaseAlias
            keyPassword = releaseKeyPassword
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("distribution")
    }
    buildTypes.create("optimized") {
        initWith(buildTypes.getByName("release"))
        applicationIdSuffix = ".debug"
        signingConfig = signingConfigs.getByName("debug")
        matchingFallbacks += listOf("release")
    }
}

dependencies {
    implementation(projects.core.common)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    implementation(libs.androidx.browser)
    implementation(libs.compose.icons.extended)
    implementation(projects.core.auth)
    implementation(projects.core.data)
    implementation(projects.core.innertube)
    implementation(projects.core.ui)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.coil.compose)
    implementation(libs.coroutines.android)
    implementation(projects.feature.home)
    implementation(projects.feature.search)
    implementation(projects.feature.library)
    implementation(projects.feature.player)
    implementation(projects.feature.auth)
    implementation(projects.feature.settings)
    implementation(projects.core.designsystem)
    implementation(projects.core.media)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.serialization.json)
    implementation(libs.profileinstaller)
}
