// xr_face_jni.cpp — JNI bridge for the native per-frame face tracking sampling.
//
// Three entry points on JniXrFaceBridge:
//
//   nativeCreateRaw() -> String[5]:
//     [0] kind:        "OK" | "ERROR" | "LOADER_MISSING"
//     [1] reason       ("" on a created tracker, or the per-source failure)
//     [2] xrResult     (decimal, "" when no OpenXR call produced one)
//     [3] faceEnabled  "1" | "0" | "" ("" = capture facts unknown — the
//                      attach never reported them)
//     [4] faceCreated  "1" | "0" | "" ("" = not attempted — the extension
//                      was not enabled, or the entry points were missing)
//
//   nativeDestroyRaw() -> String[3]:
//     [0] kind:        "OK" | "ERROR" | "LOADER_MISSING"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when none)
//
//   nativeSampleRaw(displayTimeNs) -> String[78] on success
//   (kFaceWireFieldCount), String[4] on failure
//   ([kind, reason, xrResult, "0"]):
//     [0] kind:        "OK" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when none)
//     [3] timestampNs  (decimal XrTime, "0" when none)
//     [4] valid        "1" | "0" (the runtime's isValid)
//     [5] dataSource   "VISUAL" | "AUDIO"
//     [6..75] weights  (70 decimal floats, XrFaceExpression2FB order)
//     [76..77] confidences (2 decimal floats: lower face, upper face)
//
// The Kotlin side (JniXrFaceBridge / parseNativeFaceSample*)
// parses these and treats a malformed array as loader-missing /
// error, never a crash. This file has no OpenXR dependency itself
// — xr_face.h decides at build time whether the real tracker or
// the honest stub answers. It must never throw across the JNI
// boundary: every failure path returns a well-formed array.
#include <jni.h>

#include <string>
#include <vector>

#include "xr_face.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* face_kind_name(lpquest::FaceKind kind) {
    switch (kind) {
        case lpquest::FaceKind::kOk: return "OK";
        case lpquest::FaceKind::kAbsent: return "ABSENT";
        case lpquest::FaceKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::FaceKind::kError: return "ERROR";
    }
    return "ERROR";
}

std::string code_string(bool has_code, int32_t code) {
    return has_code ? std::to_string(code) : "";
}

std::string flag_string(bool value) { return value ? "1" : "0"; }

jobjectArray new_string_array(JNIEnv* env, int size) {
    return env->NewObjectArray(
        size, env->FindClass("java/lang/String"), env->NewStringUTF(""));
}

bool fill_string_array(JNIEnv* env, jobjectArray out,
                       const std::vector<std::string>& fields) {
    if (out == nullptr) return false;
    for (size_t i = 0; i < fields.size(); ++i) {
        jstring value = to_jstring(env, fields[i]);
        if (value == nullptr) return false;
        env->SetObjectArrayElement(out, static_cast<jsize>(i), value);
        env->DeleteLocalRef(value);
    }
    return true;
}

jobjectArray fields_array(JNIEnv* env, const std::vector<std::string>& fields) {
    jobjectArray out = new_string_array(env, static_cast<int>(fields.size()));
    if (!fill_string_array(env, out, fields)) return nullptr;
    return out;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFaceBridge_nativeCreateRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::FaceCreateResult result = lpquest::create_xr_face_tracker();
    // The create kind is OK even when the tracker was not created
    // (not enabled / entry points missing) — the created flag is
    // the answer, and "" means "not attempted", like the sampler's
    // per-source flags. A loader-missing or error kind carries ""
    // for both flags: nothing was attempted.
    std::string enabled;
    std::string created;
    if (result.kind == lpquest::FaceKind::kOk) {
        enabled = flag_string(result.face_enabled);
        created = result.face_enabled ? flag_string(result.face_created) : "";
    }
    const std::vector<std::string> fields = {
        face_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        enabled,
        created,
    };
    return fields_array(env, fields);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFaceBridge_nativeDestroyRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::FaceCallResult result = lpquest::destroy_xr_face_tracker();
    const std::vector<std::string> fields = {
        face_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
    };
    return fields_array(env, fields);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFaceBridge_nativeSampleRaw(
    JNIEnv* env, jobject /* this */, jlong display_time_ns) {
    const lpquest::FaceSampleResult result =
        lpquest::sample_xr_face(static_cast<int64_t>(display_time_ns));
    if (result.kind != lpquest::FaceKind::kOk) {
        const std::vector<std::string> fields = {
            face_kind_name(result.kind),
            result.reason,
            code_string(result.has_xr_result, result.xr_result),
            "0",
        };
        return fields_array(env, fields);
    }
    std::vector<std::string> fields;
    fields.reserve(lpquest::kFaceWireFieldCount);
    fields.push_back(face_kind_name(result.kind));
    fields.push_back(result.reason);
    fields.push_back(code_string(result.has_xr_result, result.xr_result));
    fields.push_back(std::to_string(result.timestamp_ns));
    fields.push_back(flag_string(result.valid));
    fields.push_back(result.data_source == lpquest::FaceDataSource::kAudio
                         ? "AUDIO"
                         : "VISUAL");
    for (int i = 0; i < lpquest::kFaceWeightCount; ++i) {
        fields.push_back(std::to_string(result.weights[i]));
    }
    for (int i = 0; i < lpquest::kFaceConfidenceCount; ++i) {
        fields.push_back(std::to_string(result.confidences[i]));
    }
    return fields_array(env, fields);
}
