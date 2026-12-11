plugins {
    id("app.android.library.compose")
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    implementation(projects.core.common)
    implementation(libs.compose.icons.extended)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(platform(libs.okhttp.bom))
}
