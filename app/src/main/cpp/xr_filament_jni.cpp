// xr_filament_jni.cpp — JNI bridge for the native Filament Vulkan platform.
//
// Entry points on JniXrFilamentPlatformBridge:
//
//   nativeCreateRaw()  -> String[3]:
//     [0] kind:        "READY" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" when none)
//     [2] xrResult     (decimal XrResult code, "" when no OpenXR call produced one;
//                      the platform create makes no OpenXR call, so this is
//                      always "" today — the field stays so the wire matches
//                      the other bridges)
//
//   nativeDestroyRaw() -> String[3]:
//     [0] kind:        "OK" | "ERROR"
//     [1] reason       ("" on success)
//     [2] xrResult     (always "")
//
// Entry points on JniXrFilamentEngineBridge (zero-copy, part 2):
//
//   nativeCreateEngineRaw() -> String[4]:
//     [0] kind:        "READY" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" when none)
//     [2] xrResult     (decimal XrResult code, "" when no OpenXR call produced one;
//                      the Engine create makes no OpenXR call, so this is
//                      always "" — the field stays so the wire matches)
//     [3] engine       (decimal native filament::Engine* pointer, "0" when not created)
//
//   nativeDestroyEngineRaw(engine: Long) -> String[3]:
//     [0] kind:        "OK" | "ERROR"
//     [1] reason       ("" on success)
//     [2] xrResult     (always "")
//
//   nativeCreateEngineSwapChainRaw(engine: Long, xrSwapchain: Long) -> String[4]:
//     [0] kind:        "READY" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" when none)
//     [2] xrResult     (always "")
//     [3] swapchain    (decimal native filament::SwapChain* pointer, "0" when not created)
//
//   nativeAcquiredIndexRaw(viewIndex: Int) -> Int:
//     the image index the platform last acquired for the view, or -1
//     when none (no platform, no acquire yet, or the view is out of
//     range). A plain int, not a String array — the frame loop reads
//     it every frame, and -1 is the honest "none" with no reason to
//     carry.
//
// The Kotlin side (JniXrFilamentPlatformBridge /
// parseNativeFilamentPlatform / parseNativeFilamentPlatformCall and
// JniXrFilamentEngineBridge / parseNativeFilamentEngine /
// parseNativeFilamentEngineSwapchain) parses these and treats a
// malformed array as loader-missing / error, never a crash. This
// file has no OpenXR or Filament dependency itself — xr_filament.h
// decides at build time whether the real platform / Engine or the
// honest stub answer. It must never throw across the JNI boundary:
// every failure path returns a well-formed array.
#include <jni.h>

#include <string>

#include "xr_filament.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* platform_kind_name(lpquest::FilamentPlatformKind kind) {
    switch (kind) {
        case lpquest::FilamentPlatformKind::kReady: return "READY";
        case lpquest::FilamentPlatformKind::kAbsent: return "ABSENT";
        case lpquest::FilamentPlatformKind::kLoaderMissing:
            return "LOADER_MISSING";
        case lpquest::FilamentPlatformKind::kError: return "ERROR";
    }
    return "ERROR";
}

const char* engine_kind_name(lpquest::FilamentEngineKind kind) {
    switch (kind) {
        case lpquest::FilamentEngineKind::kReady: return "READY";
        case lpquest::FilamentEngineKind::kAbsent: return "ABSENT";
        case lpquest::FilamentEngineKind::kLoaderMissing:
            return "LOADER_MISSING";
        case lpquest::FilamentEngineKind::kError: return "ERROR";
    }
    return "ERROR";
}

std::string code_string(bool has_code, int32_t code) {
    return has_code ? std::to_string(code) : "";
}

jobjectArray new_string_array(JNIEnv* env, int size) {
    return env->NewObjectArray(
        size, env->FindClass("java/lang/String"), env->NewStringUTF(""));
}

bool fill_string_array(JNIEnv* env, jobjectArray out,
                       const std::string* fields, int size) {
    if (out == nullptr) return false;
    for (int i = 0; i < size; ++i) {
        jstring value = to_jstring(env, fields[i]);
        if (value == nullptr) return false;
        env->SetObjectArrayElement(out, i, value);
    }
    return true;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFilamentPlatformBridge_nativeCreateRaw(
        JNIEnv* env, jobject /*thiz*/) {
    const lpquest::FilamentPlatformResult result =
            lpquest::xr_filament_platform_create();
    const std::string fields[3] = {
        platform_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
    };
    jobjectArray out = new_string_array(env, 3);
    fill_string_array(env, out, fields, 3);
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFilamentPlatformBridge_nativeDestroyRaw(
        JNIEnv* env, jobject /*thiz*/) {
    const lpquest::FilamentPlatformCallResult result =
            lpquest::xr_filament_platform_destroy();
    const std::string fields[3] = {
        result.ok ? "OK" : "ERROR",
        result.reason,
        "",
    };
    jobjectArray out = new_string_array(env, 3);
    fill_string_array(env, out, fields, 3);
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFilamentEngineBridge_nativeCreateEngineRaw(
        JNIEnv* env, jobject /*thiz*/) {
    const lpquest::FilamentEngineResult result =
            lpquest::xr_filament_engine_create();
    const std::string fields[4] = {
        engine_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        std::to_string(result.engine),
    };
    jobjectArray out = new_string_array(env, 4);
    fill_string_array(env, out, fields, 4);
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFilamentEngineBridge_nativeDestroyEngineRaw(
        JNIEnv* env, jobject /*thiz*/, jlong engine) {
    const lpquest::FilamentPlatformCallResult result =
            lpquest::xr_filament_engine_destroy(
                static_cast<uint64_t>(engine));
    const std::string fields[3] = {
        result.ok ? "OK" : "ERROR",
        result.reason,
        "",
    };
    jobjectArray out = new_string_array(env, 3);
    fill_string_array(env, out, fields, 3);
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFilamentEngineBridge_nativeCreateEngineSwapChainRaw(
        JNIEnv* env, jobject /*thiz*/, jlong engine, jlong xr_swapchain) {
    const lpquest::FilamentEngineSwapchainResult result =
            lpquest::xr_filament_engine_swapchain_create(
                static_cast<uint64_t>(engine),
                static_cast<uint64_t>(xr_swapchain));
    const std::string fields[4] = {
        engine_kind_name(result.kind),
        result.reason,
        "",
        std::to_string(result.swapchain),
    };
    jobjectArray out = new_string_array(env, 4);
    fill_string_array(env, out, fields, 4);
    return out;
}

extern "C" JNIEXPORT jint JNICALL
Java_app_linkpoint_quest_xr_JniXrFilamentEngineBridge_nativeAcquiredIndexRaw(
        JNIEnv* /*env*/, jobject /*thiz*/, jint view_index) {
    if (view_index < 0) return -1;
    return lpquest::xr_filament_acquired_index(
        static_cast<uint32_t>(view_index));
}
