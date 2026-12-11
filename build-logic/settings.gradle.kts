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
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
rootProject.name = "build-logic"
include(":jvm-convention")
val outer = gradle.parent
val jvmOnly = outer?.extra?.properties?.get("scaffoldJvmOnly") as? Boolean
    ?: providers.gradleProperty("jvmOnly").map(String::toBoolean).getOrElse(false)
if (!jvmOnly) include(":convention")
