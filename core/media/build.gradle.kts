plugins {
    id("app.android.library")
    id("app.android.hilt")
}

dependencies {
    implementation(libs.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(libs.media3.exoplayer)
    api(libs.media3.session)
    api(projects.core.model)
    implementation(libs.coroutines.android)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.exoplayer.dash)
    implementation(libs.okhttp)
    implementation(libs.media3.datasource.okhttp)
    implementation(platform(libs.okhttp.bom))
}
