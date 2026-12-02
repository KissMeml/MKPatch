enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Maven Central rate-limits CI runners; HiddenApiBypass 6.2 is vendored here.
        maven { url = uri(rootDir.resolve("libs/maven")) }
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
    versionCatalogs {
        create("libs") {
            from(files("core/gradle/libs.versions.toml"))
        }
        create("mkpatch") {
            from(files("gradle/mkpatch.versions.toml"))
        }
    }
}

rootProject.name = "MKPatch"
include(
    ":jar",
    ":manager",
    ":meta-loader",
    ":patch",
    ":patch-loader",
    ":share:android",
    ":share:java",
)

includeBuild("core") {
    dependencySubstitution {
        substitute(module("vector:axml")).using(project(":external:axml"))
        substitute(module("vector:bridge")).using(project(":hiddenapi:bridge"))
        substitute(module("vector:legacy")).using(project(":legacy"))
        substitute(module("vector:core")).using(project(":xposed"))
        substitute(module("vector:daemon-service")).using(project(":services:daemon-service"))
        substitute(module("vector:stubs")).using(project(":hiddenapi:stubs"))
    }
}

val neoApkDir = listOf(file("../NeoApk"), file("NeoApk")).firstOrNull { it.exists() }
if (neoApkDir != null) {
    includeBuild(neoApkDir) {
        dependencySubstitution {
            substitute(module("com.github.Nk-Be:NeoApk")).using(project(":"))
            substitute(module("com.github.HSSkyBoy:NeoApk")).using(project(":"))
            substitute(module("top.nkbe:NeoApk")).using(project(":"))
        }
    }
}
