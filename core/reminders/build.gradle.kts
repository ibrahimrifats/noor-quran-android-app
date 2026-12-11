plugins {
    id("noor.android.library")
}

// Android twin of iOS NoorReminders: local notifications through WorkManager
// (survives reboots and app updates without a boot receiver).
dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:common"))
    implementation(project(":core:i18n"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
