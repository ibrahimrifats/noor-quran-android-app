// Convention plugins: the shared build setup every module applies by id
// (noor.jvm.library, noor.android.library, noor.android.feature), so a new
// module's build file is a few lines and every module builds the same way.
dependencyResolutionManagement {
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
include(":convention")
