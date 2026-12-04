// xr_filament_jni.cpp — JNI bridge for the native Filament Vulkan platform.
//
// Two entry points on JniXrFilamentPlatformBridge:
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
// The Kotlin side (JniXrFilamentPlatformBridge /
// parseNativeFilamentPlatform / parseNativeFilamentPlatformCall)
// parses these and treats a malformed array as loader-missing /
// error, never a crash. This file has no OpenXR or Filament
// dependency itself — xr_filament.h decides at build time whether
// the real platform or the honest stub answer. It must never throw
// across the JNI boundary: every failure path returns a
// well-formed array.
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
