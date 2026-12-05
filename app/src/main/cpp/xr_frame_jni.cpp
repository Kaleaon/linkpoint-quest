// xr_frame_jni.cpp — JNI bridge for the native OpenXR frame loop.
//
// Seven entry points on JniXrFrameBridge:
//
//   nativeCreateSpacesRaw() / nativeDestroySpacesRaw() /
//   nativeBeginFrameRaw() /
//   nativeEndFrameRaw(left, right, hasLayers, quadImageIndex,
//                     quadPose, quadWidthM, quadHeightM)
//       -> String[3]:
//     [0] kind:        "OK" | "ERROR" | "LOADER_MISSING"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when no OpenXR call produced one)
//
//   The endFrame quad arguments carry the login panel's quad layer
//   (docs/M2-VR-PANELS.md): quadImageIndex is -1 when the frame
//   has no panel (then quadPose is null and the sizes are 0), and
//   quadPose is a 7-double array [px, py, pz, qx, qy, qz, qw] —
//   the panel's pose in the LOCAL reference space — when the frame
//   does. A malformed pose array degrades to no quad layer, never
//   a crash and never an invented pose.
//
//   nativeWaitFrameRaw() -> String[6]:
//     [0] kind:        "OK" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] shouldRender "1" | "0"
//     [2] predictedDisplayTimeNs (decimal XrTime, "0" when none)
//     [3] predictedDisplayPeriodNs (decimal XrTime, "0" when none)
//     [4] reason       ("" on success)
//     [5] xrResult     (decimal, "" when none)
//
//   nativeLocateViewsRaw(displayTimeNs) -> String[12 + 12 * viewCount]
//   on success (viewCount is 2 for PRIMARY_STEREO), String[4] on
//   failure ([kind, reason, xrResult, "0"]):
//     [0] kind:        "OK" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" on success)
//     [2] xrResult     (decimal, "" when none)
//     [3] viewCount    (decimal, "0" on failure)
//     [4..6]   head position x y z (decimal doubles)
//     [7..10]  head orientation x y z w (decimal doubles)
//     [11]     head flags (decimal: bit0 position valid,
//               bit1 orientation valid)
//     per view (12 fields each, view 0 LEFT then view 1 RIGHT):
//     [0..2]   position x y z
//     [3..6]   orientation x y z w
//     [7..10]  fov angleLeft angleRight angleUp angleDown
//     [11]     view flags (decimal: bit0 position valid,
//               bit1 orientation valid)
//
//   nativePollEventsRaw() -> String[4]:
//     [0] kind:        "OK" | "ERROR" | "LOADER_MISSING"
//     [1] sessionState "NONE" | "IDLE" | "READY" | "SYNCHRONIZED" |
//                      "VISIBLE" | "FOCUSED" | "STOPPING" | "EXITING" |
//                      "LOSS_PENDING" ("" when the call failed)
//     [2] reason       ("" on success)
//     [3] xrResult     (decimal, "" when none)
//
// The Kotlin side (JniXrFrameBridge / parseNativeFrame*) parses
// these and treats a malformed array as loader-missing / error,
// never a crash. This file has no OpenXR dependency itself —
// xr_frame.h decides at build time whether the real frame loop or
// the honest stub answers. It must never throw across the JNI
// boundary: every failure path returns a well-formed array.
#include <jni.h>

#include <string>
#include <vector>

#include "xr_frame.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* frame_kind_name(lpquest::FrameKind kind) {
    switch (kind) {
        case lpquest::FrameKind::kOk: return "OK";
        case lpquest::FrameKind::kAbsent: return "ABSENT";
        case lpquest::FrameKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::FrameKind::kError: return "ERROR";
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

jobjectArray call_result_array(JNIEnv* env,
                               const lpquest::FrameCallResult& result) {
    const std::vector<std::string> fields = {
        frame_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
    };
    jobjectArray out = new_string_array(
        env, static_cast<int>(fields.size()));
    if (!fill_string_array(env, out, fields)) return nullptr;
    return out;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativeCreateSpacesRaw(
    JNIEnv* env, jobject /* this */) {
    return call_result_array(env, lpquest::create_xr_frame_spaces());
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativeDestroySpacesRaw(
    JNIEnv* env, jobject /* this */) {
    return call_result_array(env, lpquest::destroy_xr_frame_spaces());
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativeWaitFrameRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::FrameWaitResult result = lpquest::wait_xr_frame();
    const std::vector<std::string> fields = {
        frame_kind_name(result.kind),
        result.should_render ? "1" : "0",
        std::to_string(result.predicted_display_time_ns),
        std::to_string(result.predicted_display_period_ns),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
    };
    jobjectArray out = new_string_array(
        env, static_cast<int>(fields.size()));
    if (!fill_string_array(env, out, fields)) return nullptr;
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativeBeginFrameRaw(
    JNIEnv* env, jobject /* this */) {
    return call_result_array(env, lpquest::begin_xr_frame());
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativeLocateViewsRaw(
    JNIEnv* env, jobject /* this */, jlong display_time_ns) {
    const lpquest::FrameViewsResult result =
        lpquest::locate_xr_views(static_cast<int64_t>(display_time_ns));
    if (result.kind != lpquest::FrameKind::kOk) {
        const std::vector<std::string> fields = {
            frame_kind_name(result.kind),
            result.reason,
            code_string(result.has_xr_result, result.xr_result),
            "0",
        };
        jobjectArray out = new_string_array(
            env, static_cast<int>(fields.size()));
        if (!fill_string_array(env, out, fields)) return nullptr;
        return out;
    }
    std::vector<std::string> fields;
    fields.reserve(12 + 12 * result.views.size());
    fields.push_back(frame_kind_name(result.kind));
    fields.push_back(result.reason);
    fields.push_back(
        code_string(result.has_xr_result, result.xr_result));
    fields.push_back(std::to_string(result.views.size()));
    fields.push_back(std::to_string(result.head_position[0]));
    fields.push_back(std::to_string(result.head_position[1]));
    fields.push_back(std::to_string(result.head_position[2]));
    fields.push_back(std::to_string(result.head_orientation[0]));
    fields.push_back(std::to_string(result.head_orientation[1]));
    fields.push_back(std::to_string(result.head_orientation[2]));
    fields.push_back(std::to_string(result.head_orientation[3]));
    const int head_flags =
        (result.head_position_valid ? 1 : 0) |
        (result.head_orientation_valid ? 2 : 0);
    fields.push_back(std::to_string(head_flags));
    for (const lpquest::FrameView& view : result.views) {
        fields.push_back(std::to_string(view.position[0]));
        fields.push_back(std::to_string(view.position[1]));
        fields.push_back(std::to_string(view.position[2]));
        fields.push_back(std::to_string(view.orientation[0]));
        fields.push_back(std::to_string(view.orientation[1]));
        fields.push_back(std::to_string(view.orientation[2]));
        fields.push_back(std::to_string(view.orientation[3]));
        fields.push_back(std::to_string(view.fov_left));
        fields.push_back(std::to_string(view.fov_right));
        fields.push_back(std::to_string(view.fov_up));
        fields.push_back(std::to_string(view.fov_down));
        const int view_flags =
            (view.position_valid ? 1 : 0) |
            (view.orientation_valid ? 2 : 0);
        fields.push_back(std::to_string(view_flags));
    }
    jobjectArray out = new_string_array(
        env, static_cast<int>(fields.size()));
    if (!fill_string_array(env, out, fields)) return nullptr;
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativeEndFrameRaw(
    JNIEnv* env, jobject /* this */, jint left_image_index,
    jint right_image_index, jboolean has_layers, jint quad_image_index,
    jdoubleArray quad_pose, jdouble quad_width_m, jdouble quad_height_m) {
    lpquest::XrQuadLayer quad_layer;
    const lpquest::XrQuadLayer* quad = nullptr;
    if (quad_image_index >= 0 && quad_pose != nullptr) {
        const jsize pose_len = env->GetArrayLength(quad_pose);
        if (pose_len == 7) {
            jdouble pose[7];
            env->GetDoubleArrayRegion(quad_pose, 0, 7, pose);
            quad_layer.image_index = static_cast<int32_t>(quad_image_index);
            quad_layer.position[0] = pose[0];
            quad_layer.position[1] = pose[1];
            quad_layer.position[2] = pose[2];
            quad_layer.orientation[0] = pose[3];
            quad_layer.orientation[1] = pose[4];
            quad_layer.orientation[2] = pose[5];
            quad_layer.orientation[3] = pose[6];
            quad_layer.width_m = quad_width_m;
            quad_layer.height_m = quad_height_m;
            quad = &quad_layer;
        }
        // A malformed pose array degrades to no quad layer — the
        // frame still ends with its projection layer, never with
        // an invented panel pose.
    }
    return call_result_array(
        env, lpquest::end_xr_frame(static_cast<int32_t>(left_image_index),
                                   static_cast<int32_t>(right_image_index),
                                   has_layers == JNI_TRUE, quad));
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrFrameBridge_nativePollEventsRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::FrameEventsResult result = lpquest::poll_xr_events();
    const std::vector<std::string> fields = {
        frame_kind_name(result.kind),
        result.kind == lpquest::FrameKind::kOk
            ? lpquest::frame_session_state_name(result.state)
            : "",
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
    };
    jobjectArray out = new_string_array(
        env, static_cast<int>(fields.size()));
    if (!fill_string_array(env, out, fields)) return nullptr;
    return out;
}
