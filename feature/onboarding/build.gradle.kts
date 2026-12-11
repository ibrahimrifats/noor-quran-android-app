plugins {
    id("noor.android.feature")
}

dependencies {
    implementation(project(":core:settings"))
    implementation(libs.androidx.compose.material.icons.extended)
    // rememberLauncherForActivityResult: the notification prompt needs an Activity.
    implementation(libs.androidx.activity.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
