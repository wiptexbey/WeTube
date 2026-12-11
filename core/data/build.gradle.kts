plugins {
    id("app.android.library")
    id("app.android.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(platform(libs.okhttp.bom))
    testImplementation(libs.okhttp)
    testImplementation(libs.coroutines.test)
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.innertube)
    implementation(projects.core.network)
    api(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.auth)
    implementation(projects.core.extractor)
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.jump3r)
    implementation(libs.media3.muxer)
    implementation("androidx.media3:media3-container:${libs.versions.media3.get()}")
}

tasks.withType<Test>().configureEach {
    systemProperty("video.liveProbe", providers.gradleProperty("liveProbe").getOrElse("false"))
}
