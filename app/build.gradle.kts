plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ztemeshmanager.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.ztemeshmanager.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 114
        versionName = "0.8.8"
    }

    // Keep Java and Kotlin bytecode targets aligned for Newly's release build.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
