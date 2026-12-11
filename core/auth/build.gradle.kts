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
