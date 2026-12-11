pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        exclusiveContent {
            forRepository { maven("https://jitpack.io") }
            filter { includeGroup("com.github.TeamNewPipe") }
        }
    }
}

rootProject.name = "PLACEHOLDER_APP_NAME"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

val requestedTasks = gradle.startParameter.taskNames
val scopedJvmTasks = requestedTasks.isNotEmpty() && requestedTasks.all {
    it.matches(Regex(":core:(common|model|innertube):[^:]+"))
}
val jvmOnly =
    providers.gradleProperty("jvmOnly").map(String::toBoolean).getOrElse(false) || scopedJvmTasks
// Included-build settings use this flag without depending on the Android SDK.
gradle.extra["scaffoldJvmOnly"] = jvmOnly
includeBuild("build-logic")

include(":core:common", ":core:model", ":core:innertube")
if (!jvmOnly) {
    include(":app")
    include(":core:network", ":core:auth", ":core:datastore", ":core:database")
    include(":core:data", ":core:media", ":core:designsystem", ":core:ui", ":core:extractor")
    include(":feature:home", ":feature:search", ":feature:library")
    include(":feature:player", ":feature:auth", ":feature:settings")
}
