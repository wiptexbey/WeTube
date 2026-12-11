plugins {
    id("app.android.library")
    id("app.android.hilt")
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    implementation(projects.core.common)
    implementation(libs.serialization.json)
    // Already used at runtime by the extractor; its public browse helpers expose these types.
    implementation("com.github.TeamNewPipe:nanojson:e9d656ddb49a412a5a0a5d5ef20ca7ef09549996") // Verified in extractor v0.27.1 POM.
    api(projects.core.model)
    implementation(projects.core.innertube)
    implementation(libs.extractor) {
        // The used extractor executes Rhino directly, without the desktop JSR-223 bridge.
        exclude(group = "org.mozilla", module = "rhino-engine")
    }
    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)
    implementation(libs.coroutines.android)
}

tasks.withType<Test>().configureEach {
    systemProperty("video.liveProbe", providers.gradleProperty("liveProbe").getOrElse("false"))
}
