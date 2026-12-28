plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "site.bschecker"
    compileSdk = 36
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    defaultConfig {
        applicationId = "site.bschecker"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.02"
    }
}
dependencies {
    implementation("androidx.documentfile:documentfile:1.0.1")
}
