plugins {
    id("noor.android.feature")
}

dependencies {
    implementation(project(":core:settings"))
    implementation(project(":core:audio"))
    implementation(project(":core:recitation"))
    implementation(libs.androidx.compose.material.icons.extended)
    // rememberLauncherForActivityResult: the microphone is asked for when a take starts.
    implementation(libs.androidx.activity.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
