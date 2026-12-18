plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    val releaseStorePath = System.getenv("ONPULSE_STORE_FILE")
    val ciDebugStorePath = System.getenv("ONPULSE_DEBUG_STORE_FILE")
    signingConfigs {
        create("ciDebug") {
            if (!ciDebugStorePath.isNullOrBlank()) {
                storeFile = file(ciDebugStorePath)
                storePassword = System.getenv("ONPULSE_DEBUG_STORE_PASSWORD")
                keyAlias = System.getenv("ONPULSE_DEBUG_KEY_ALIAS")
                keyPassword = System.getenv("ONPULSE_DEBUG_KEY_PASSWORD")
            }
        }
        create("release") {
            if (!releaseStorePath.isNullOrBlank()) {
                storeFile = file(releaseStorePath)
                storePassword = System.getenv("ONPULSE_STORE_PASSWORD")
                keyAlias = System.getenv("ONPULSE_KEY_ALIAS")
                keyPassword = System.getenv("ONPULSE_KEY_PASSWORD")
            }
        }
    }
    namespace = "com.bunker.onpulse"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.bunker.onpulse"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "0.6.5"
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }
    buildTypes {
        getByName("debug") {
            if (!ciDebugStorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("ciDebug")
            }
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation(files("libs/libXray.aar"))
    debugImplementation("androidx.compose.ui:ui-tooling")
}
