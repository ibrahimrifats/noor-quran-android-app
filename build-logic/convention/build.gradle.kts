plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "noor.jvm.library"
            implementationClass = "NoorJvmLibraryPlugin"
        }
        register("androidLibrary") {
            id = "noor.android.library"
            implementationClass = "NoorAndroidLibraryPlugin"
        }
        register("androidFeature") {
            id = "noor.android.feature"
            implementationClass = "NoorAndroidFeaturePlugin"
        }
    }
}
