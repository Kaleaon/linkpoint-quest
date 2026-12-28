// xr_sample.h — native per-frame capture sampling for linkpoint-quest.
//
// M3 step (docs/M3-SAMPLING.md): the first live signal. The attach
// (xr_session.cpp) enables the capture extensions and resolves the
// three-state capabilities; this module turns those capabilities
// into per-frame samples — action sets for the eye-gaze pose and
// the Touch controllers, hand trackers for the 26-joint hands,
// the Meta body tracker for the body skeleton — and hands the
// Kotlin feed one packed sample per frame. The feed
// (quest/xr/CaptureSampler) turns the sample into a TrackedPose;
// the grid egress that consumes the pose is the next chunk, not
// this one.
//
// Same honesty rules as the probe / session / frame loop
// (xr_probe.h / xr_session.h / xr_frame.h): a result returns a
// kind, never crashes, and never invents a native result code.
// has_xr_result is 1 only when a real OpenXR call produced the
// code. A failure that is this code's own check (no session
// attached, capture not created, a source never set up) carries
// no code at all.
//
// One capture at a time: the native state is a single static
// SampleState in xr_sample.cpp. create() while created returns
// kError ("already created") — never a second action set, never a
// leak. destroy() is safe to call when nothing is created (a
// success, not an error), and the session's own cleanup destroys
// the capture first if it is still there, so no action space /
// tracker / reference space can outlive its session. sample()
// needs a created capture and a begun frame is NOT required —
// the sampler takes the display time the frame loop's wait
// produced and samples the sources at that time; a sample call
// outside a frame is legal (the harness samples without one).
//
// Best-effort per source: a source whose extension was not
// enabled is simply not set up (its *_enabled flag false); a
// source whose setup failed (a missing entry point, a rejected
// interaction profile, a tracker the runtime would not create)
// is recorded in the create result and sampled as invalid — it
// never fails the create, and never fails a frame. A sample whose
// sync fails is an error; a sample whose individual locate fails
// reports that source invalid for the frame and keeps the rest.
// Poses are runtime-verbatim in the session's LOCAL space (OpenXR
// Y-up, -Z forward) — the Kotlin feed converts them to
// avatar-local (z-up, +X facing); this module never converts.
#pragma once

#include <cstdint>
#include <string>

namespace lpquest {

enum class SampleKind : int32_t {
    kOk = 0,
    kAbsent = 1,         // no session attached / no runtime
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // runtime answered but the call failed
};

// One located pose: position + orientation in the sampler's LOCAL
// space, as the runtime reported them. valid is false when the
// runtime did not stand behind the pose this frame (the numbers
// are zeros then, never a stale pose).
struct SamplePose {
    double position[3] = {0.0, 0.0, 0.0};
    double orientation[4] = {0.0, 0.0, 0.0, 1.0};
    bool valid = false;
};

/** One controller (one hand): grip + aim poses, trigger / grip floats 0..1. */
struct ControllerSample {
    SamplePose grip;
    SamplePose aim;
    // 0 when the action is inactive — an inactive trigger reads as
    // released, never as a held value from an earlier frame.
    float trigger = 0.0f;
    float grip_value = 0.0f;
    // M4 touch input (docs/M4-TOUCH-LOCOMOTION.md): the thumbstick
    // axes (-1..1; +X is stick-right, +Y is stick-up / forward)
    // and the face-button bitmask — bit 0 primary (A right /
    // X left), bit 1 secondary (B right / Y left), bit 2 menu
    // (left only; the right subaction has no menu button). 0 when
    // the touch actions were not created or the profile
    // suggestion did not bind them — never a stale value.
    float thumbstick_x = 0.0f;
    float thumbstick_y = 0.0f;
    uint32_t buttons = 0;
};

/** The hand-tracking joint count (XR_HAND_JOINT_COUNT_EXT, spec). */
inline constexpr int kSampleHandJointCount = 26;

/** One hand-tracking joint: position + validity, as the runtime reported it. */
struct HandJointSample {
    double position[3] = {0.0, 0.0, 0.0};
    bool position_valid = false;
    bool orientation_valid = false;
};

/** One hand's 26-joint sample. valid is false when the tracker is not active this frame. */
struct HandSample {
    bool valid = false;
    HandJointSample joints[kSampleHandJointCount];
    // The wrist joint's orientation (joint 1) — the only joint
    // orientation the feed needs (HandMapper takes the wrist
    // rotation; finger bends come from joint positions).
    double wrist_orientation[4] = {0.0, 0.0, 0.0, 1.0};
    bool wrist_orientation_valid = false;
};

/** The body joints the wire carries (JointId order, see below). */
inline constexpr int kSampleBodyJointCount = 13;

/** One body joint: position + orientation in LOCAL space, as the runtime reported it. */
struct BodyJointSample {
    double position[3] = {0.0, 0.0, 0.0};
    double orientation[4] = {0.0, 0.0, 0.0, 1.0};
    bool valid = false;
};

// The 13 body joints the wire carries, in wire order — JointId
// order (pelvis, torso, chest, neck, head, collar L/R, shoulder
// L/R, elbow L/R, wrist L/R) — as XR_BODY_JOINT_*_FB values.
// The FB enum values are spec-stable (OpenXR 1.1), so the table
// is plain ints: no SDK dependency, host-testable in both builds.
// The real build static-asserts each entry against the SDK enum
// (xr_sample.cpp), so a header change that renumbered a joint
// would fail the compile, not the device.
//
//   pelvis       XR_BODY_JOINT_HIPS_FB            = 1
//   torso        XR_BODY_JOINT_SPINE_MIDDLE_FB    = 3
//   chest        XR_BODY_JOINT_CHEST_FB           = 5
//   neck         XR_BODY_JOINT_NECK_FB            = 6
//   head         XR_BODY_JOINT_HEAD_FB            = 7
//   collar L     XR_BODY_JOINT_LEFT_SCAPULA_FB    = 9
//   collar R     XR_BODY_JOINT_RIGHT_SCAPULA_FB   = 14
//   shoulder L   XR_BODY_JOINT_LEFT_SHOULDER_FB   = 8
//   shoulder R   XR_BODY_JOINT_RIGHT_SHOULDER_FB  = 13
//   elbow L      XR_BODY_JOINT_LEFT_ARM_LOWER_FB  = 11  (bone-origin
//                convention: the lower-arm bone starts at the elbow)
//   elbow R      XR_BODY_JOINT_RIGHT_ARM_LOWER_FB = 16
//   wrist L      XR_BODY_JOINT_LEFT_HAND_WRIST_FB = 19
//   wrist R      XR_BODY_JOINT_RIGHT_HAND_WRIST_FB = 45
//
// The FB body set has no leg joints (its 70 joints are the upper
// body + hands) — hips / knees / ankles stay with the torso
// estimator's stance legs (docs/TRACKING.md), flagged ESTIMATED.
inline constexpr int kSampleBodyJointFbIndices[kSampleBodyJointCount] = {
    1, 3, 5, 6, 7, 9, 14, 8, 13, 11, 16, 19, 45,
};

// The JNI wire field count (String[] from nativeSampleRaw, see
// xr_sample_jni.cpp): 4 header + 8 gaze + 2 x 18 controllers +
// 2 x 109 hands (1 valid + 26 x 4 joints + 4 wrist orientation) +
// 105 body (1 valid + 13 x 8 joints) + 6 touch (M4: per
// controller, thumbstick X, thumbstick Y, button bitmask — at the
// tail, so the established offsets never shift). The Kotlin parser
// (NativeXrSample.kt) checks the same arithmetic; a mismatch is a
// malformed sample, never a half-read one.
inline constexpr int kSampleWireFieldCount =
    4 + 8 + 2 * 18 + 2 * (1 + 26 * 4 + 4) + (1 + 13 * 8) + 6;

// The touch button bits (ControllerSample::buttons): bit 0
// primary (A right / X left), bit 1 secondary (B right / Y
// left), bit 2 menu (left only).
inline constexpr uint32_t kTouchButtonPrimary = 1u << 0;
inline constexpr uint32_t kTouchButtonSecondary = 1u << 1;
inline constexpr uint32_t kTouchButtonMenu = 1u << 2;

// One capture-create call: which sources were set up. A source
// the attach did not enable has *_enabled false and was never
// attempted (its *_created flag is false with no failure behind
// it); a source that was attempted and failed has *_created false
// and its reason in `reason`. kind is kOk when the sampler itself
// exists and sampling can run — even when every source failed,
// because the sampler still reports all-invalid samples honestly.
// body_joint_set names the body-tracker's joint set ("default" /
// "full_body_meta", "" when no body tracker was created).
struct SampleCreateResult {
    SampleKind kind = SampleKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
    bool eye_enabled = false;
    bool hand_enabled = false;
    bool body_enabled = false;
    bool controllers_enabled = false;
    bool eye_created = false;
    bool hand_created = false;
    bool body_created = false;
    bool controllers_created = false;
    std::string body_joint_set;
};

// One per-frame sample: the packed capture state at
// display_time_ns. kind is kOk when the sync + locates ran —
// per-source validity lives in the flags, so an OK sample can
// still carry an invalid gaze / hand / body (occlusion, tracking
// loss, a source never set up). kind is kError only when the
// sample call itself failed (no capture created, xrSyncActions
// failed); then every source is invalid and the timestamp is 0.
struct SampleResult {
    SampleKind kind = SampleKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
    int64_t timestamp_ns = 0;
    SamplePose gaze;
    ControllerSample left_controller;
    ControllerSample right_controller;
    HandSample left_hand;
    HandSample right_hand;
    bool body_valid = false;
    BodyJointSample body_joints[kSampleBodyJointCount];
};

// A create / destroy call result: kind is kOk on success and
// kError otherwise, with the same code rules as the other modules.
struct SampleCallResult {
    SampleKind kind = SampleKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// Creates the capture: the action set + gaze / controller actions
// + Touch interaction profile suggestion + hand trackers + body
// tracker + the sampler's own LOCAL reference space, on the
// attached session. With LINKPOINT_QUEST_HAVE_OPENXR this runs the
// real create; without the SDK it returns the honest shipped-stub
// answer: kLoaderMissing, no code. Requires an attached session;
// a failed create leaves nothing behind. Never throws.
SampleCreateResult create_xr_capture();

// Destroys the capture: trackers, action spaces, action set, LOCAL
// space. Safe to call when nothing is created — that is a success
// with an empty reason, not an error. Also called by the session
// cleanup, so a capture never outlives its session. Never throws.
SampleCallResult destroy_xr_capture();

// Samples every set-up source at display_time_ns (the frame
// loop's predicted display time). Requires a created capture.
// [sample_eye] is the eye-capture gate (docs/M5-EYE-GAZE-SKIP.md):
// false skips the eye-gaze action locate entirely — the gaze
// fields stay invalid and no gaze data is read from the runtime
// at all — while the controllers / hands / body sample exactly as
// before. The action-set sync still runs (the controllers need
// it); only the gaze locate is skipped. Never throws.
SampleResult sample_xr_capture(int64_t display_time_ns, bool sample_eye, bool sample_hands, bool sample_body);

// Whether a capture is currently created (for the host test and
// for the JNI layer's own bookkeeping; the Kotlin side does not
// depend on it).
bool xr_capture_created();

}  // namespace lpquest
