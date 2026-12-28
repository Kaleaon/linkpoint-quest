plugins {
    alias(libs.plugins.android.application)
    // No `kotlin.android` plugin: AGP 9.0+ has built-in Kotlin
    // support and applying it fails configure ("The
    // 'org.jetbrains.kotlin.android' plugin is no longer required
    // for Kotlin support since AGP 9.0" — first Gradle build,
    // Dec 5, 2026). The `kotlin` compiler-options block below
    // still applies through AGP's built-in support; the
    // serialization compiler plugin stays, it is a separate
    // plugin AGP does not provide.
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.linkpoint.quest"
    compileSdk = 37
    // NDK r27c (27.2.12479018) is the NDK installed on the dev VM
    // (~/workspace/tools/android-build/android-ndk-r27c). AGP
    // 9.1.1's default NDK is 28.2.13676358, which is NOT installed
    // here, so the version is pinned explicitly to the installed
    // r27c — an unpinned build fails configure ([CXX1104]) when
    // the NDK AGP finds disagrees with its default.
    // compileSdk 37 (not 36): Filament 1.81.0's AAR metadata
    // requires dependents to compile against API 37 or later
    // (:app:checkDebugAarMetadata failed on 36, Dec 5, 2026).
    // AGP 9.1.1 is the minimum AGP that supports API 37
    // (developer.android.com) — AGP 8.6.0 failed the same check
    // even at compileSdk 37, because 8.6.0 itself was only
    // tested up to 35. The trunk's proven set is AGP 9.1.1 /
    // Kotlin 2.4.0 / Gradle 9.3.1 (remote main, Dec 5, 2026).
    ndkVersion = "27.2.12479018"

    defaultConfig {
        applicationId = "app.linkpoint.quest"
        // Quest 2 floor (Android 10). Quest 1 is not targeted.
        minSdk = 29
        // targetSdk 35, not 37: the trunk's pin (remote main, Dec 5,
        // 2026). Targeting past what the viewer needs opts into
        // Android 16 runtime behaviour for nothing — the Quest OS
        // builds are Android 12L/13/14-based, so 35 is the
        // conservative pin and 37 stays compile-only.
        targetSdk = 35
        // Build identity (M6 step 908,
        // docs/M6-BUILD-VERSION.md): this declaration is the
        // single source of truth — the shell reads the
        // installed package's versionName back at runtime
        // (questPackageVersionName) for the login `version`,
        // so the grid, Horizon settings and any future about /
        // self-update surface cannot disagree. Still 0.1.0
        // pre-release (no release scheme is claimed; that
        // stays Joe's call with distribution), suffix
        // advanced M1 -> M6 to name the current milestone,
        // versionCode 1 -> 2, the smallest monotonic step,
        // so an M6 build installs as newer than every M1
        // build without burning headroom a future scheme
        // Joe picks might want. UNVERIFIED-ON-DEVICE.
        versionCode = 2
        versionName = "0.1.0-M6"

        // Filament native dirs (zero-copy M2) as CMake -D defines.
        // They live HERE, not in android.externalNativeBuild.cmake:
        // AGP 8.6.0's top-level CmakeOptions only carries `path` (+
        // `buildStagingDirectory`) — `arguments` does not exist on
        // it (read off the AGP 8.6.0 jar, Dec 5, 2026; the first
        // Gradle build failed script compilation on exactly this).
        // The placement is unchanged under AGP 9.1.1 (configure
        // passes with it).
        // Both dirs come from gradle properties
        // (-PfilamentNativeDir=... -PfilamentJniDir=...); unset
        // means "" and CMake builds the honest stubs, so a plain
        // build never fails on a missing dir. See
        // docs/M2-ZEROCOPY-PART2.md for the layout.
        externalNativeBuild {
            cmake {
                arguments += "-DFILAMENT_NATIVE_DIR=${project.findProperty("filamentNativeDir") ?: ""}"
                arguments += "-DFILAMENT_JNI_DIR=${project.findProperty("filamentJniDir") ?: ""}"
            }
        }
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
    // Kotlin 2.4 removed the legacy android.kotlinOptions String
    // jvmTarget (a hard script-compilation error); the
    // compilerOptions DSL is the replacement, matching the trunk.
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            // The vendored trunk DynamicCubemap (M6 step 403)
            // uses unnamed local variables (val _ = ...),
            // still experimental at Kotlin 2.4 — enable it
            // rather than diverge the byte-identical vendor.
            freeCompilerArgs.add("-XXLanguage:+UnnamedLocalVariables")
        }
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }

    // Native OpenXR probe (M1 loader step): libquest_xr in
    // src/main/cpp. The CMake step is optional at configure time —
    // without the OpenXR SDK it builds the honest no-runtime stub.
    // A real Quest build needs the NDK (the probe links the loader
    // from the AAR below). Gradle runs on the dev VM since the Dec 4,
    // 2026 IPv4-stack fix — see docs/GRADLE-BUILD.md for the
    // invocation; the first build completed Dec 5, 2026
    // (BUILD SUCCESSFUL, 15m 58s).
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            // The -D defines for the Filament native dirs live in
            // defaultConfig.externalNativeBuild.cmake above (the
            // top-level block only takes `path` — read off the AGP
            // 8.6.0 jar, Dec 5, 2026; unchanged under 9.1.1).
            // See docs/M2-ZEROCOPY-PART2.md for the layout + the
            // invocation, and docs/GRADLE-BUILD.md for the first
            // real Gradle build (Dec 5, 2026).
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
    // `for` is a Kotlin keyword — the catalog accessor needs the
    // backticks (the first Gradle build failed script compilation
    // on the bare `libs.openxr.loader.for.android`).
    implementation(libs.openxr.loader.`for`.android)
}
