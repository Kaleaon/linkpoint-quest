// xr_sample_jni.cpp — JNI bridge for the native per-frame capture sampling.
//
// Three entry points on JniXrSampleBridge:
//
//   nativeCreateRaw() -> String[8]:
//     [0] kind:        "OK" | "ERROR" | "LOADER_MISSING"
//     [1] reason       ("" on success, or the per-source failure list)
//     [2] xrResult     (decimal, "" when no OpenXR call produced one)
//     [3] eyeCreated   "1" | "0" | "" ("" = not attempted — extension not enabled)
//     [4] handCreated  "1" | "0" | ""
//     [5] bodyCreated  "1" | "0" | ""
//     [6] controllersCreated "1" | "0" | ""
//     [7] bodyJointSet "default" | "full_body_meta" | ""
//
//   nativeDestroyRaw() -> String[3]:
//     [0] kind:        "OK" | "ERROR" | "LOADER_MISSING"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when none)
//
//   nativeSampleRaw(displayTimeNs, sampleEye) -> String[377] on success
//   (kSampleWireFieldCount), String[4] on failure
//   ([kind, reason, xrResult, "0"]):
//     sampleEye false (docs/M5-EYE-GAZE-SKIP.md) skips the eye-gaze
//     action locate on the native side — the gaze fields still
//     arrive, as invalid zeros, so the wire shape never changes
//     and the Kotlin parser needs no special case.
//     [0] kind:        "OK" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when none)
//     [3] timestampNs  (decimal XrTime, "0" when none)
//     [4] gazeValid    "1" | "0"
//     [5..11] gaze pose: position x y z, orientation x y z w (decimal
//             doubles; zeros when invalid)
//     per controller (LEFT then RIGHT, 18 fields each):
//     [0]     gripValid "1" | "0"
//     [1..7]  grip pose: position x y z, orientation x y z w
//     [8]     aimValid "1" | "0"
//     [9..15] aim pose: position x y z, orientation x y z w
//     [16]    trigger (decimal float 0..1)
//     [17]    grip value (decimal float 0..1)
//     per hand (LEFT then RIGHT, 109 fields each):
//     [0]     handValid "1" | "0"
//     per joint (26 x 4 fields, XR_EXT_hand_tracking order):
//     [0..2]  position x y z
//     [3]     flags (decimal: bit0 position valid, bit1 orientation valid)
//     wrist orientation (4 fields): x y z w (zeros when invalid)
//     body (105 fields):
//     [0]     bodyValid "1" | "0"
//     per joint (13 x 8 fields, kSampleBodyJointFbIndices order):
//     [0..2]  position x y z
//     [3..6]  orientation x y z w
//     [7]     valid "1" | "0" (position and orientation both valid)
//     touch tail (6 fields, M4 — docs/M4-TOUCH-LOCOMOTION.md):
//     appended after the body so the established offsets never
//     shift; [371..373] left, [374..376] right:
//     [0]     thumbstick X (decimal float -1..1)
//     [1]     thumbstick Y (decimal float -1..1)
//     [2]     buttons (decimal int bitmask: bit0 primary, bit1
//             secondary, bit2 menu)
//
// The Kotlin side (JniXrSampleBridge / parseNativeSample*)
// parses these and treats a malformed array as loader-missing /
// error, never a crash. This file has no OpenXR dependency itself
// — xr_sample.h decides at build time whether the real sampler or
// the honest stub answers. It must never throw across the JNI
// boundary: every failure path returns a well-formed array.
#include <jni.h>

#include <string>
#include <vector>

#include "xr_sample.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* sample_kind_name(lpquest::SampleKind kind) {
    switch (kind) {
        case lpquest::SampleKind::kOk: return "OK";
        case lpquest::SampleKind::kAbsent: return "ABSENT";
        case lpquest::SampleKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::SampleKind::kError: return "ERROR";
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

void push_pose(std::vector<std::string>* fields,
               const lpquest::SamplePose& pose) {
    for (int i = 0; i < 3; ++i) fields->push_back(std::to_string(pose.position[i]));
    for (int i = 0; i < 4; ++i) fields->push_back(std::to_string(pose.orientation[i]));
}

void push_controller(std::vector<std::string>* fields,
                     const lpquest::ControllerSample& controller) {
    fields->push_back(flag_string(controller.grip.valid));
    push_pose(fields, controller.grip);
    fields->push_back(flag_string(controller.aim.valid));
    push_pose(fields, controller.aim);
    fields->push_back(std::to_string(controller.trigger));
    fields->push_back(std::to_string(controller.grip_value));
}

void push_hand(std::vector<std::string>* fields,
               const lpquest::HandSample& hand) {
    fields->push_back(flag_string(hand.valid));
    for (int j = 0; j < lpquest::kSampleHandJointCount; ++j) {
        const lpquest::HandJointSample& joint = hand.joints[j];
        for (int i = 0; i < 3; ++i) {
            fields->push_back(std::to_string(joint.position[i]));
        }
        const int flags = (joint.position_valid ? 1 : 0) |
                          (joint.orientation_valid ? 2 : 0);
        fields->push_back(std::to_string(flags));
    }
    for (int i = 0; i < 4; ++i) {
        fields->push_back(std::to_string(hand.wrist_orientation[i]));
    }
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSampleBridge_nativeCreateRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SampleCreateResult result = lpquest::create_xr_capture();
    auto created_flag = [](bool enabled, bool created) -> std::string {
        if (!enabled) return "";
        return created ? "1" : "0";
    };
    const std::vector<std::string> fields = {
        sample_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        created_flag(result.eye_enabled, result.eye_created),
        created_flag(result.hand_enabled, result.hand_created),
        created_flag(result.body_enabled, result.body_created),
        created_flag(result.controllers_enabled, result.controllers_created),
        result.body_joint_set,
    };
    return fields_array(env, fields);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSampleBridge_nativeDestroyRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SampleCallResult result = lpquest::destroy_xr_capture();
    const std::vector<std::string> fields = {
        sample_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
    };
    return fields_array(env, fields);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSampleBridge_nativeSampleRaw(
    JNIEnv* env, jobject /* this */, jlong display_time_ns, jboolean sample_eye, jboolean sample_hands, jboolean sample_body) {
    const lpquest::SampleResult result = lpquest::sample_xr_capture(
        static_cast<int64_t>(display_time_ns), sample_eye == JNI_TRUE,
        sample_hands == JNI_TRUE, sample_body == JNI_TRUE);
    if (result.kind != lpquest::SampleKind::kOk) {
        const std::vector<std::string> fields = {
            sample_kind_name(result.kind),
            result.reason,
            code_string(result.has_xr_result, result.xr_result),
            "0",
        };
        return fields_array(env, fields);
    }
    std::vector<std::string> fields;
    fields.reserve(lpquest::kSampleWireFieldCount);
    fields.push_back(sample_kind_name(result.kind));
    fields.push_back(result.reason);
    fields.push_back(code_string(result.has_xr_result, result.xr_result));
    fields.push_back(std::to_string(result.timestamp_ns));
    fields.push_back(flag_string(result.gaze.valid));
    push_pose(&fields, result.gaze);
    push_controller(&fields, result.left_controller);
    push_controller(&fields, result.right_controller);
    push_hand(&fields, result.left_hand);
    push_hand(&fields, result.right_hand);
    fields.push_back(flag_string(result.body_valid));
    for (int i = 0; i < lpquest::kSampleBodyJointCount; ++i) {
        const lpquest::BodyJointSample& joint = result.body_joints[i];
        for (int k = 0; k < 3; ++k) fields.push_back(std::to_string(joint.position[k]));
        for (int k = 0; k < 4; ++k) fields.push_back(std::to_string(joint.orientation[k]));
        fields.push_back(flag_string(joint.valid));
    }
    // M4 touch tail: per controller, thumbstick X, thumbstick Y,
    // button bitmask (LEFT then RIGHT) — appended, never inserted,
    // so the offsets above never shift.
    for (int i = 0; i < 2; ++i) {
        const lpquest::ControllerSample& controller =
            i == 0 ? result.left_controller : result.right_controller;
        fields.push_back(std::to_string(controller.thumbstick_x));
        fields.push_back(std::to_string(controller.thumbstick_y));
        fields.push_back(std::to_string(controller.buttons));
    }
    return fields_array(env, fields);
}
