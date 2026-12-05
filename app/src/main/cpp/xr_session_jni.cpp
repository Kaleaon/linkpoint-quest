// xr_session_jni.cpp — JNI bridge for the native OpenXR session attach.
//
// Four entry points on JniXrSessionBridge:
//
//   nativeAttachRaw()  -> String[15]:
//     [0] kind:        "ATTACHED" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] runtimeName  ("" when none)
//     [2] systemName   ("" when none)
//     [3] reason       ("" when none)
//     [4] xrResult     (decimal XrResult code, "" when no OpenXR call produced one)
//     [5] vkResult     (decimal VkResult code, "" when no Vulkan call produced one)
//     [6] viewConfig   "PRIMARY_STEREO" (what begin binds; "" when not attached)
//     [7] eyeGazeEnabled       "1" | "0" ("" when the attach never reported capture facts)
//     [8] handTrackingEnabled  "1" | "0" ("")
//     [9] bodyTrackingEnabled  "1" | "0" ("")
//     [10] eyeGazeSupported    "1" | "0" ("")
//     [11] handTrackingSupported "1" | "0" ("")
//     [12] bodyTrackingSupported "1" | "0" ("")
//     [13] faceTrackingEnabled  "1" | "0" ("") — M5, docs/M5-FACE-TRACKING.md
//     [14] faceTrackingSupported "1" | "0" ("") — the visual support flag only
//   The capture fields (M3, docs/M3-CAPTURE.md) ride the attach
//   result because the extensions are enabled at instance creation:
//   "1"/"0" only when the native attach reached the
//   system-properties query; "" otherwise (unknown — the Kotlin
//   side reads them as null, never as false).
//
//   nativeBeginRaw() / nativeEndRaw() / nativeDetachRaw() -> String[4]:
//     [0] kind:        "OK" | "ERROR"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when none)
//     [3] vkResult     (decimal, "" when none)
//
// The Kotlin side (JniXrSessionBridge / parseNativeAttach /
// parseNativeSessionCall) parses these and treats a malformed array
// as loader-missing / error, never a crash. This file has no OpenXR
// dependency itself — xr_session.h decides at build time whether
// the real attach or the honest stub answers. It must never throw
// across the JNI boundary: every failure path returns a
// well-formed array.
#include <jni.h>

#include <string>

#include "xr_session.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* attach_kind_name(lpquest::AttachKind kind) {
    switch (kind) {
        case lpquest::AttachKind::kAttached: return "ATTACHED";
        case lpquest::AttachKind::kAbsent: return "ABSENT";
        case lpquest::AttachKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::AttachKind::kError: return "ERROR";
    }
    return "ERROR";
}

std::string code_string(bool has_code, int32_t code) {
    return has_code ? std::to_string(code) : "";
}

std::string flag_string(bool known, bool value) {
    return known ? (value ? "1" : "0") : "";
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
        env->DeleteLocalRef(value);
    }
    return true;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSessionBridge_nativeAttachRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::AttachResult result = lpquest::attach_xr_session();

    const std::string fields[15] = {
        attach_kind_name(result.kind),
        result.runtime_name,
        result.system_name,
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        code_string(result.has_vk_result, result.vk_result),
        result.kind == lpquest::AttachKind::kAttached
            ? "PRIMARY_STEREO"
            : "",
        flag_string(result.capture_known, result.eye_gaze_enabled),
        flag_string(result.capture_known, result.hand_tracking_enabled),
        flag_string(result.capture_known, result.body_tracking_enabled),
        flag_string(result.capture_known, result.eye_gaze_supported),
        flag_string(result.capture_known, result.hand_tracking_supported),
        flag_string(result.capture_known, result.body_tracking_supported),
        flag_string(result.capture_known, result.face_tracking_enabled),
        flag_string(result.capture_known, result.face_tracking_supported),
    };
    jobjectArray out = new_string_array(env, 15);
    if (!fill_string_array(env, out, fields, 15)) return nullptr;
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSessionBridge_nativeBeginRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SessionCallResult result = lpquest::begin_xr_session();

    const std::string fields[4] = {
        result.kind == lpquest::AttachKind::kAttached ? "OK" : "ERROR",
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        code_string(result.has_vk_result, result.vk_result),
    };
    jobjectArray out = new_string_array(env, 4);
    if (!fill_string_array(env, out, fields, 4)) return nullptr;
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSessionBridge_nativeEndRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SessionCallResult result = lpquest::end_xr_session();

    const std::string fields[4] = {
        result.kind == lpquest::AttachKind::kAttached ? "OK" : "ERROR",
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        code_string(result.has_vk_result, result.vk_result),
    };
    jobjectArray out = new_string_array(env, 4);
    if (!fill_string_array(env, out, fields, 4)) return nullptr;
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSessionBridge_nativeDetachRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SessionCallResult result = lpquest::detach_xr_session();

    const std::string fields[4] = {
        result.kind == lpquest::AttachKind::kAttached ? "OK" : "ERROR",
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        code_string(result.has_vk_result, result.vk_result),
    };
    jobjectArray out = new_string_array(env, 4);
    if (!fill_string_array(env, out, fields, 4)) return nullptr;
    return out;
}
