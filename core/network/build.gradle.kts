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
