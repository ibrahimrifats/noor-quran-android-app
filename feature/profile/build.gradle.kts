plugins {
    id("noor.android.feature")
}

dependencies {
    implementation(project(":core:settings"))
    implementation(project(":core:recitation"))
    implementation(libs.androidx.compose.material.icons.extended)
    testImplementation(libs.kotlinx.coroutines.test)
}
