plugins {
    id("com.android.application") // Kotlin sudah bawaan sejak AGP 9
}

android {
    namespace = "com.screenmasjid"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.screenmasjid"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("com.google.zxing:core:3.3.3") // 3.4+ bermasalah di Android lama
}
