// xr_frame.h — native OpenXR frame loop for linkpoint-quest.
//
// M2 step: the per-frame calls that drive the renderer through
// the stereo frame driver — xrWaitFrame / xrBeginFrame /
// xrLocateViews (+ xrLocateSpace for the head pose) / xrEndFrame —
// plus xrPollEvent for the session-state changes that tell the
// loop to stop, and the LOCAL + VIEW reference spaces the locate
// calls need.
//
// Same honesty rules as the probe / session / swapchain / copy
// (xr_probe.h / xr_session.h / xr_swapchain.h / xr_copy.h): a
// result returns a kind, never crashes, and never invents a
// native result code. has_xr_result is 1 only when a real OpenXR
// call produced the code. A failure that is this code's own check
// (no session attached, no frame spaces, no frame begun, a view
// count that is not 2) carries no code at all.
//
// One frame loop at a time: the native state is a single static
// FrameState in xr_frame.cpp. create_spaces() while created
// returns kError ("already created") — never a second pair.
// destroy_spaces() is safe to call when nothing is created (a
// success, not an error), and the session's own cleanup destroys
// the spaces first if they are still there, so a live space can
// never outlive its session. wait / begin / locate / end need the
// spaces and a begun frame in the order the loop uses them:
// wait -> begin -> locate -> render (Kotlin side) -> end. An end
// with layers needs located views for the frame's display time
// and the swapchain images the driver acquired (the Kotlin side
// passes the image indices; the swapchain handles come from
// xr_swapchain.h). An end without layers is the empty frame the
// spec wants when shouldRender is false (or when the frame was
// skipped): begin + end with no layers, so the runtime keeps its
// pacing. All entry points are safe to call in any order; calls
// that make no sense in the current state return kError with a
// reason, never a crash and never a fake frame.
#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace lpquest {

enum class FrameKind : int32_t {
    kOk = 0,
    kAbsent = 1,         // no session attached / no runtime
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // runtime answered but the call failed
};

// The session states the frame loop cares about, as the strings
// the Kotlin side maps onto XrFrameSessionState. "NONE" means no
// session-state event arrived in this poll — the session state is
// unchanged, not unknown.
enum class FrameSessionState : int32_t {
    kNone = 0,
    kIdle = 1,
    kReady = 2,
    kSynchronized = 3,
    kVisible = 4,
    kFocused = 5,
    kStopping = 6,
    kExiting = 7,
    kLossPending = 8,
};

const char* frame_session_state_name(FrameSessionState state);

// A call result: kind is kOk on success and kError otherwise,
// with the same code rules as the other modules.
struct FrameCallResult {
    FrameKind kind = FrameKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// One xrWaitFrame call: whether the runtime wants a rendered
// frame this tick, and the predicted display time / period (XrTime
// nanoseconds, 0 when the call did not produce them).
struct FrameWaitResult {
    FrameKind kind = FrameKind::kError;
    bool should_render = false;
    int64_t predicted_display_time_ns = 0;
    int64_t predicted_display_period_ns = 0;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// One located view: pose + FOV + validity, as the runtime
// reported it for this frame's display time. position/orientation
// are the view's pose in the LOCAL reference space; the FOV angles
// are radians (XrFovf, left/down negative). position_valid /
// orientation_valid come from the view state flags — a view whose
// pose is not valid must not be rendered from; the Kotlin side
// skips the frame instead.
struct FrameView {
    double position[3] = {0.0, 0.0, 0.0};
    double orientation[4] = {0.0, 0.0, 0.0, 1.0};
    double fov_left = 0.0;
    double fov_right = 0.0;
    double fov_up = 0.0;
    double fov_down = 0.0;
    bool position_valid = false;
    bool orientation_valid = false;
};

// One xrLocateViews (+ head pose) call: the head pose in the
// LOCAL space (from xrLocateSpace on the VIEW space) plus one
// FrameView per PRIMARY_STEREO view, in view order (view 0 LEFT,
// view 1 RIGHT). views holds exactly 2 entries for kOk; a runtime
// that reports any other view count is an error, never a
// half-built frame — the whole shell (swapchains, driver,
// renderer) is built on PRIMARY_STEREO being two views.
struct FrameViewsResult {
    FrameKind kind = FrameKind::kError;
    double head_position[3] = {0.0, 0.0, 0.0};
    double head_orientation[4] = {0.0, 0.0, 0.0, 1.0};
    bool head_position_valid = false;
    bool head_orientation_valid = false;
    std::vector<FrameView> views;  // exactly 2 for kOk
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// One xrPollEvent drain: the latest session state seen in this
// drain (kNone when no session-state event arrived), whether any
// state event arrived at all, and the failure facts when the
// poll itself failed.
struct FrameEventsResult {
    FrameKind kind = FrameKind::kError;
    FrameSessionState state = FrameSessionState::kNone;
    bool state_changed = false;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// Creates the LOCAL + VIEW reference spaces on the attached
// session. With LINKPOINT_QUEST_HAVE_OPENXR this runs the real
// create; without the SDK it returns the honest shipped-stub
// answer: kLoaderMissing, no code. Requires an attached session;
// a failed create leaves nothing behind. Never throws.
FrameCallResult create_xr_frame_spaces();

// Destroys the frame spaces. Safe to call when nothing is created
// — that is a success with an empty reason, not an error. Also
// called by the session cleanup, so spaces never outlive their
// session. Never throws.
FrameCallResult destroy_xr_frame_spaces();

// One xrWaitFrame call on the attached session. Requires the
// frame spaces. Never throws.
FrameWaitResult wait_xr_frame();

// One xrBeginFrame call on the attached session. Requires the
// frame spaces and no frame already begun. Never throws.
FrameCallResult begin_xr_frame();

// Locates the head pose + both views for display_time (the
// predicted display time from wait_xr_frame). Requires the frame
// spaces and a begun frame. Never throws.
FrameViewsResult locate_xr_views(int64_t display_time_ns);

// One quad layer for xrEndFrame: the login panel's quad
// swapchain image (already acquired, filled, and released — the
// spec requires release before xrEndFrame), its pose in the LOCAL
// reference space (position xyz + orientation xyzw), and its
// physical size in metres. The pose + size come from the Kotlin
// panel controller (VrPanel.kt); the image index from the quad
// module's acquire-fill-release call. The quad layer is submitted
// after the projection layer, so it composites in front of the
// world. image_index -1 means "no quad" and is only valid when
// the caller passes no quad at all (nullptr) — a non-null quad
// with an out-of-range index is an error, never a skipped layer.
struct XrQuadLayer {
    int32_t image_index = -1;
    double position[3] = {0.0, 0.0, 0.0};
    double orientation[4] = {0.0, 0.0, 0.0, 1.0};
    double width_m = 0.0;
    double height_m = 0.0;
};

// One xrEndFrame call. Requires a begun frame. With has_layers
// true it submits the projection layer built from the located
// views of this frame's display time, with the swapchain images
// the driver acquired (left_image_index / right_image_index are
// the indices acquire returned; -1 means "no image" and is an
// error when layers are wanted) — and, when quad is non-null, the
// login panel's quad layer after it (projection first, quad
// second: the layers composite back-to-front in array order, so
// the panel sits in front of the world). With has_layers false it
// submits an empty frame — the path for shouldRender == false and
// for a skipped frame — and a quad is ignored there (an empty
// frame carries no layers at all). Either way the frame is no
// longer begun afterwards. Never throws.
FrameCallResult end_xr_frame(int32_t left_image_index,
                             int32_t right_image_index, bool has_layers,
                             const XrQuadLayer* quad = nullptr);

// Drains the runtime's event queue (bounded: at most 32 events
// per call) and reports the latest session state seen. Unknown
// event types are drained and ignored; an empty queue is kOk
// with state kNone, not an error. Requires an attached session.
// Never throws.
FrameEventsResult poll_xr_events();

// Whether the frame spaces are currently created (for the host
// test and for the JNI layer's own bookkeeping; the Kotlin side
// does not depend on it).
bool xr_frame_spaces_created();

// Whether a frame is currently begun (for the host test; the
// Kotlin side tracks this itself).
bool xr_frame_begun();

}  // namespace lpquest
