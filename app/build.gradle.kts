plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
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

    // Native OpenXR probe (M1 loader step): libquest_xr in
    // src/main/cpp. The CMake step is optional at configure time —
    // without the OpenXR SDK it builds the honest no-runtime stub.
    // A real Quest build needs the NDK (the probe links the loader
    // from the AAR below); the dev VM never runs Gradle.
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            // Filament native dirs (zero-copy M2): the static
            // libs for the Vulkan platform + the AAR's
            // libfilament-jni.so for the Engine step. Both come
            // from gradle properties
            // (-PfilamentNativeDir=... -PfilamentJniDir=...);
            // unset means "" and CMake builds the honest stubs,
            // so a plain build never fails on a missing dir. See
            // docs/M2-ZEROCOPY-PART2.md for the layout + the
            // invocation. UNVERIFIED: Gradle never runs on the
            // dev VM (it was fixed there Dec 4, 2026 — a later
            // run can verify this build for real).
            arguments += "-DFILAMENT_NATIVE_DIR=${project.findProperty("filamentNativeDir") ?: ""}"
            arguments += "-DFILAMENT_JNI_DIR=${project.findProperty("filamentJniDir") ?: ""}"
        }
    }
}

// M1 core-login binding: coroutines for the trunk Http transport
// (Dispatchers.IO) and serialization-json for the vendored trunk
// Login.kt (Grid custom-list encode/decode). Versions in
// gradle/libs.versions.toml match the trunk's verified set.
dependencies {
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    // Filament 1.81.0 (M2 renderer step, the trunk's current pin):
    // the stereo renderer runs the Vulkan backend into offscreen
    // render targets. No filamat-android yet — no runtime material
    // compilation in this step (the sky-only scene needs none).
    implementation(libs.filament.android)
    // OpenXR loader (Khronos 1.1.65, the pin in docs/SEAM.md): the
    // native probe links it when the SDK is present at build time.
    // The AAR ships the arm64-v8a loader .so the APK needs.
    implementation(libs.openxr.loader.for.android)
}
