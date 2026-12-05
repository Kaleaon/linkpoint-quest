// xr_face.cpp — native per-frame face tracking sampling for linkpoint-quest.
//
// M5 step 2 (docs/M5-FACE-SAMPLING.md): one XR_FB_face_tracker2FB,
// created visual-only against the attached session, read once per
// frame at the frame loop's predicted display time. The weights are
// copied position-for-position from the runtime's array into the
// JNI wire — this module never reorders, never interprets, and
// never logs them.
#include "xr_face.h"

#include <cstring>

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
#include <openxr/openxr.h>

#include "xr_session.h"
#endif

namespace lpquest {

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// --- result helpers (same shape as the sampler module's) ----------
FaceCallResult call_error(const std::string& reason) {
    FaceCallResult out;
    out.kind = FaceKind::kError;
    out.reason = reason;
    return out;
}

FaceCallResult call_xr_error(const std::string& reason, XrResult rc) {
    FaceCallResult out;
    out.kind = FaceKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

FaceCreateResult create_error(const std::string& reason) {
    FaceCreateResult out;
    out.kind = FaceKind::kError;
    out.reason = reason;
    return out;
}

FaceCreateResult create_xr_error(const std::string& reason, XrResult rc) {
    FaceCreateResult out;
    out.kind = FaceKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

FaceSampleResult sample_error(const std::string& reason) {
    FaceSampleResult out;
    out.kind = FaceKind::kError;
    out.reason = reason;
    return out;
}

FaceSampleResult sample_xr_error(const std::string& reason, XrResult rc) {
    FaceSampleResult out;
    out.kind = FaceKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

// The weight / confidence counts against the SDK enums — a header
// change that renumbered the set fails this compile, not the
// device. The enum spot checks pin the order the wire copies:
// first weight is the left brow lowerer, last is tongue retreat.
static_assert(XR_FACE_EXPRESSION2_COUNT_FB == kFaceWeightCount, "70 weights");
static_assert(XR_FACE_CONFIDENCE2_COUNT_FB == kFaceConfidenceCount,
              "2 confidences");
static_assert(XR_FACE_EXPRESSION2_BROW_LOWERER_L_FB == 0, "first weight");
static_assert(XR_FACE_EXPRESSION2_TONGUE_RETREAT_FB == 69, "last weight");
static_assert(XR_FACE_TRACKING_DATA_SOURCE2_VISUAL_FB == 0, "visual source");
static_assert(XR_FACE_TRACKING_DATA_SOURCE2_AUDIO_FB == 1, "audio source");

// Loads an extension entry point through xrGetInstanceProcAddr.
// Extension functions are not loader exports — the pointer is the
// only way in — so a missing pointer means the tracker cannot be
// created, never a link error.
template <typename T>
bool load_proc(XrInstance instance, const char* name, T* out) {
    PFN_xrVoidFunction fn = nullptr;
    if (XR_FAILED(xrGetInstanceProcAddr(instance, name, &fn)) || fn == nullptr) {
        return false;
    }
    *out = reinterpret_cast<T>(fn);
    return true;
}

// The one face tracker. All handles start null; cleanup destroys
// the tracker, guarded per handle and per entry point.
struct FaceState {
    bool created = false;
    PFN_xrCreateFaceTracker2FB create_tracker = nullptr;
    PFN_xrDestroyFaceTracker2FB destroy_tracker = nullptr;
    PFN_xrGetFaceExpressionWeights2FB get_weights = nullptr;
    XrFaceTracker2FB tracker = XR_NULL_HANDLE;
    bool tracker_created = false;
};

FaceState g_face;

// Destroys everything create() built, guarded per handle. Safe to
// call on a half-built state (a failed create) and on an empty one.
void cleanup_face() {
    if (g_face.tracker != XR_NULL_HANDLE &&
        g_face.destroy_tracker != nullptr) {
        g_face.destroy_tracker(g_face.tracker);
        g_face.tracker = XR_NULL_HANDLE;
    }
    g_face.created = false;
    g_face.tracker_created = false;
}

}  // namespace

FaceCreateResult create_xr_face_tracker() {
    if (g_face.created) {
        return create_error("Face tracker is already created");
    }
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return create_error("No OpenXR session attached — attach first");
    }
    const XrCaptureFacts facts = xr_session_capture_facts();

    FaceCreateResult out;
    out.kind = FaceKind::kOk;
    out.face_enabled = facts.face_tracking_enabled;
    if (!facts.face_tracking_enabled) {
        // The attach never enabled XR_FB_face_tracking2 — the
        // tracker is never attempted, and the create still
        // answers OK: the module exists, the tracker does not.
        out.reason = "Face tracking was not enabled at attach";
        return out;
    }

    // The v2 entry points are not loader exports — resolve them
    // through xrGetInstanceProcAddr, like the hand / body
    // trackers in the sampler. A missing pointer is a recorded
    // failure, never a link error and never a failed create.
    if (!load_proc(handles.instance, "xrCreateFaceTracker2FB",
                   &g_face.create_tracker) ||
        !load_proc(handles.instance, "xrDestroyFaceTracker2FB",
                   &g_face.destroy_tracker) ||
        !load_proc(handles.instance, "xrGetFaceExpressionWeights2FB",
                   &g_face.get_weights)) {
        out.reason =
            "Face tracking v2 entry points are not available on this runtime";
        return out;
    }

    // Visual only: the face cameras, never microphone-inferred
    // motion. Requesting audio would let the runtime answer with
    // speech-inferred weights — the sampler (step 2's Kotlin
    // feed) refuses audio data, and the tracker never asks for it.
    XrFaceTrackingDataSource2FB sources[1] = {
        XR_FACE_TRACKING_DATA_SOURCE2_VISUAL_FB,
    };
    XrFaceTrackerCreateInfo2FB create_info{
        XR_TYPE_FACE_TRACKER_CREATE_INFO2_FB};
    create_info.faceExpressionSet = XR_FACE_EXPRESSION_SET2_DEFAULT_FB;
    create_info.requestedDataSourceCount = 1;
    create_info.requestedDataSources = sources;
    XrFaceTracker2FB tracker = XR_NULL_HANDLE;
    XrResult rc = g_face.create_tracker(handles.session, &create_info, &tracker);
    if (XR_FAILED(rc)) {
        FaceCreateResult failed = create_xr_error(
            "xrCreateFaceTracker2FB failed", rc);
        cleanup_face();
        return failed;
    }
    g_face.tracker = tracker;
    g_face.tracker_created = true;
    g_face.created = true;
    out.face_created = true;
    out.data_source = "visual";
    return out;
}

FaceCallResult destroy_xr_face_tracker() {
    cleanup_face();
    FaceCallResult out;
    out.kind = FaceKind::kOk;
    return out;
}

FaceSampleResult sample_xr_face(int64_t display_time_ns) {
    if (!g_face.created || g_face.tracker == XR_NULL_HANDLE ||
        g_face.get_weights == nullptr) {
        return sample_error("Face tracker is not created — create it first");
    }
    float weights[kFaceWeightCount] = {};
    float confidences[kFaceConfidenceCount] = {};
    XrFaceExpressionInfo2FB info{XR_TYPE_FACE_EXPRESSION_INFO2_FB};
    info.time = static_cast<XrTime>(display_time_ns);
    XrFaceExpressionWeights2FB expression{
        XR_TYPE_FACE_EXPRESSION_WEIGHTS2_FB};
    expression.weightCount = kFaceWeightCount;
    expression.weights = weights;
    expression.confidenceCount = kFaceConfidenceCount;
    expression.confidences = confidences;
    XrResult rc = g_face.get_weights(g_face.tracker, &info, &expression);
    if (XR_FAILED(rc)) {
        return sample_xr_error("xrGetFaceExpressionWeights2FB failed", rc);
    }
    FaceSampleResult out;
    out.kind = FaceKind::kOk;
    out.timestamp_ns = display_time_ns;
    out.valid = expression.isValid == XR_TRUE;
    out.data_source =
        expression.dataSource == XR_FACE_TRACKING_DATA_SOURCE2_AUDIO_FB
            ? FaceDataSource::kAudio
            : FaceDataSource::kVisual;
    for (int i = 0; i < kFaceWeightCount; ++i) {
        out.weights[i] = weights[i];
    }
    for (int i = 0; i < kFaceConfidenceCount; ++i) {
        out.confidences[i] = confidences[i];
    }
    return out;
}

bool xr_face_tracker_created() { return g_face.created; }

#else  // no OpenXR SDK at build time

FaceCreateResult create_xr_face_tracker() {
    FaceCreateResult out;
    out.kind = FaceKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no face tracking on this build";
    out.has_xr_result = false;
    return out;
}

FaceCallResult destroy_xr_face_tracker() {
    FaceCallResult out;
    out.kind = FaceKind::kOk;  // stub: nothing was ever created
    return out;
}

FaceSampleResult sample_xr_face(int64_t /* display_time_ns */) {
    FaceSampleResult out;
    out.kind = FaceKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no face tracking on this build";
    return out;
}

bool xr_face_tracker_created() { return false; }

#endif

}  // namespace lpquest
