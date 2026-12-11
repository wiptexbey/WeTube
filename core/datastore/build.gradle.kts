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
