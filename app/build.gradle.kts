import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Keys come from secrets.properties (git-ignored; copy secrets.properties.example)
 * or, in CI, from environment variables. Only public values belong here: the
 * Supabase publishable key and the Quran Lab app key are both meant to ship
 * in apps and are protected by row-level security and package + signature
 * binding. Never put a server secret in an app.
 */
val secrets = Properties().apply {
    val file = rootProject.file("secrets.properties")
    if (file.isFile) file.inputStream().use(::load)
}

fun secret(name: String, default: String = ""): String = secrets.getProperty(name) ?: System.getenv(name) ?: default

fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val productionWebOrigin = "https://learnquranwithai.org"

android {
    namespace = "com.noor.quran"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.noor.quran"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", quoted(secret("SUPABASE_URL")))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", quoted(secret("SUPABASE_PUBLISHABLE_KEY")))
        buildConfigField("String", "QURANLAB_KEY", quoted(secret("QURANLAB_KEY")))
    }

    buildTypes {
        debug {
            // NOOR_WEB_ORIGIN=http://10.0.2.2:3000 points a debug build at `make dev` in the web repo.
            buildConfigField("String", "WEB_ORIGIN", quoted(secret("NOOR_WEB_ORIGIN", productionWebOrigin)))
        }
        release {
            buildConfigField("String", "WEB_ORIGIN", quoted(productionWebOrigin))
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // The app module is the composition root: the only module that sees every
    // adapter. Features see ports only (docs/architecture.md).
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:storage"))
    implementation(project(":core:data"))
    implementation(project(":core:audio"))
    implementation(project(":core:recitation"))
    implementation(project(":core:i18n"))
    implementation(project(":core:design"))
    implementation(project(":core:settings"))
    implementation(project(":core:reminders"))
    implementation(project(":feature:home"))
    implementation(project(":feature:reader"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:ramadan"))
    implementation(project(":feature:feedback"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.tooling)
}
