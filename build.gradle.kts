import org.jlleitschuh.gradle.ktlint.KtlintExtension

buildscript {
    // KGP and AGP must share the parent classloader for built-in Kotlin.
    // Keep the Android artifact out of explicitly scoped JVM-only builds.
    if (gradle.extra["scaffoldJvmOnly"] != true) {
        dependencies {
            classpath(libs.android.gradlePlugin)
        }
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ktlint)
}

val ktlintVersion = libs.versions.ktlint.get()
allprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    extensions.configure<KtlintExtension> {
        version.set(ktlintVersion)
        android.set(true)
        filter {
            exclude("**/build/**", "**/.scaffold/**", "**/.gradle/**")
        }
    }
}

tasks.wrapper {
    gradleVersion = libs.versions.gradle.get()
    distributionType = Wrapper.DistributionType.BIN
}
