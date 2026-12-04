plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "app.linkpoint.quest"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.linkpoint.quest"
        // Quest 2 floor (Android 10). Quest 1 is not targeted.
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        // M1 skeleton: probe + login form, UNVERIFIED-ON-DEVICE.
        versionName = "0.1.0-M1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

// No dependencies yet: the linkpoint-base Android binding and the
// Filament stereo renderer land in the next M1 / M2 steps. Until then
// the shell is self-contained Kotlin + platform views.
dependencies {
}
