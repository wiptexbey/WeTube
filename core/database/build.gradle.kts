plugins {
    id("app.android.library")
    id("app.android.hilt")
    id("app.android.room")
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.coroutines.core)
}
