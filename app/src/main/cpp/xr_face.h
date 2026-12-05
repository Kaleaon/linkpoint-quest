// xr_face.h — native per-frame face tracking sampling for linkpoint-quest.
//
// M5 step 2 (docs/M5-FACE-SAMPLING.md): the first live face signal.
// The attach (xr_session.cpp) enables XR_FB_face_tracking2 and
// resolves the three-state face capability; this module turns that
// capability into per-frame samples — one XR_FB_face_tracker2FB,
// created visual-only, read once per frame at the frame loop's
// predicted display time — and hands the Kotlin feed one packed
// sample per frame. The feed (quest/xr/FaceSampler) smooths the
// weights and hands one FaceFrame to the frame loop; the avatar
// face drive that consumes it is the next chunk, not this one.
//
// Same honesty rules as the capture sampler (xr_sample.h): a
// result returns a kind, never crashes, and never invents a native
// result code. has_xr_result is 1 only when a real OpenXR call
// produced the code. A failure that is this code's own check (no
// session attached, tracker not created) carries no code at all.
//
// One tracker at a time: the native state is a single static
// FaceState in xr_face.cpp. create() while created returns kError
// ("already created") — never a second tracker, never a leak.
// destroy() is safe to call when nothing is created (a success,
// not an error), and the session's own cleanup destroys the
// tracker first if it is still there, so no tracker can outlive
// its session. sample() needs a created tracker; a sample call
// outside a frame is legal (the harness samples without one).
//
// Best-effort create: the tracker is only attempted when the
// attach enabled face tracking; a missing entry point or a
// runtime that refuses the tracker is recorded in the create
// result and sampled as invalid — it never fails the create, and
// never fails a frame. Only the visual data source is ever
// requested: audio face tracking (microphone-inferred motion) is
// never enabled, and a runtime that answers a sample with audio
// data is reported as such so the Kotlin feed can refuse it —
// the weights are never blended across sources.
//
// The 70 weights are copied position-for-position from the
// runtime's XrFaceExpressionWeights2FB array into the wire, in
// XrFaceExpression2FB order (the same order as the Kotlin
// FaceExpression enum, docs/M5-FACE-TRACKING.md) — this module
// never reorders, never interprets, and never logs them.
#pragma once

#include <cstdint>
#include <string>

namespace lpquest {

enum class FaceKind : int32_t {
    kOk = 0,
    kAbsent = 1,         // no session attached / no runtime
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // runtime answered but the call failed
};

/** The face weight count (XR_FACE_EXPRESSION2_COUNT_FB, spec). */
inline constexpr int kFaceWeightCount = 70;

/** The face confidence count (XR_FACE_CONFIDENCE2_COUNT_FB, spec). */
inline constexpr int kFaceConfidenceCount = 2;

/** The v2 data source of a face sample (XrFaceTrackingDataSource2FB). */
enum class FaceDataSource : int32_t {
    kVisual = 0,  // the headset's face cameras
    kAudio = 1,   // microphone-inferred face motion
};

// The JNI wire field count (String[] from nativeSampleRaw, see
// xr_face_jni.cpp): 4 header + valid + data source + 70 weights +
// 2 confidences. The Kotlin parser (NativeXrFace.kt) checks the
// same arithmetic; a mismatch is a malformed sample, never a
// half-read one.
inline constexpr int kFaceWireFieldCount =
    4 + 1 + 1 + kFaceWeightCount + kFaceConfidenceCount;

// One face-tracker-create call: whether the tracker was set up.
// face_enabled false means the attach did not enable face
// tracking (its *_enabled flag false) and the tracker was never
// attempted — face_created false with no failure behind it. A
// tracker that was attempted and failed has face_created false
// and its reason in `reason`. kind is kOk when the module itself
// exists and sampling can run — even when the tracker was not
// created, because the module still reports all-invalid samples
// honestly. data_source names the requested source ("visual"
// when a tracker was created, "" otherwise).
struct FaceCreateResult {
    FaceKind kind = FaceKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
    bool face_enabled = false;
    bool face_created = false;
    std::string data_source;
};

// One per-frame face sample: the 70 weights + 2 confidences at
// display_time_ns. kind is kOk when the get ran — validity lives
// in `valid` (the runtime's XrFaceExpressionWeights2FB.isValid),
// so an OK sample can still carry an invalid frame (the face
// cameras lost the face this frame) and the weights are whatever
// the runtime left in the array. kind is kError only when the
// sample call itself failed (no tracker created, xrGetFaceExpressionWeights2FB
// failed); then the weights are zeros and the timestamp is 0.
struct FaceSampleResult {
    FaceKind kind = FaceKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
    int64_t timestamp_ns = 0;
    bool valid = false;
    FaceDataSource data_source = FaceDataSource::kVisual;
    float weights[kFaceWeightCount] = {};
    float confidences[kFaceConfidenceCount] = {};
};

// A create / destroy call result: kind is kOk on success and
// kError otherwise, with the same code rules as the other modules.
struct FaceCallResult {
    FaceKind kind = FaceKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// Creates the face tracker (visual data source only) on the
// attached session. With LINKPOINT_QUEST_HAVE_OPENXR this runs
// the real create; without the SDK it returns the honest
// shipped-stub answer: kLoaderMissing, no code. Requires an
// attached session; a failed create leaves nothing behind. Never
// throws.
FaceCreateResult create_xr_face_tracker();

// Destroys the face tracker. Safe to call when nothing is created
// — that is a success with an empty reason, not an error. Also
// called by the session cleanup, so a tracker never outlives its
// session. Never throws.
FaceCallResult destroy_xr_face_tracker();

// Samples the face weights at display_time_ns (the frame loop's
// predicted display time). Requires a created tracker. Never
// throws.
FaceSampleResult sample_xr_face(int64_t display_time_ns);

// Whether a face tracker is currently created (for the host test
// and for the JNI layer's own bookkeeping; the Kotlin side does
// not depend on it).
bool xr_face_tracker_created();

}  // namespace lpquest
