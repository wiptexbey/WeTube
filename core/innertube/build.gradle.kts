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
