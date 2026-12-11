plugins {
    `kotlin-dsl`
}
kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}
dependencies {
    implementation(libs.kotlin.gradlePlugin)
    implementation(libs.kotlin.serialization.gradlePlugin)
}
gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "app.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
    }
}
