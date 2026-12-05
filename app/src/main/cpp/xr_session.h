// xr_session.h — native OpenXR session attach for linkpoint-quest.
//
// M2 step: create the OpenXR instance (with XR_KHR_vulkan_enable2),
// build the Vulkan instance + device through the loader's enable2
// helpers, and xrCreateSession with an XrGraphicsBindingVulkanKHR.
// Begin/end/destroy are here too; the swapchain and the frame loop
// are the next M2 steps, not this one.
//
// M3 capture seams (docs/M3-CAPTURE.md): the attach instance also
// enables the capture extensions the runtime offers — eye gaze
// (XR_EXT_eye_gaze_interaction), hand tracking
// (XR_EXT_hand_tracking) and body tracking (XR_FB_body_tracking) —
// and reads each one's system-properties support flag, so the
// shell can resolve the three-state tracking capabilities at
// attach time. A missing capture extension never fails the attach:
// only the extensions the runtime enumerated are enabled, and the
// facts say which ones those were (capture_known false when the
// attach never got far enough to report them).
//
// M5 face tracking (docs/M5-FACE-TRACKING.md): the same seam, one
// more extension — face tracking (XR_FB_face_tracking2, the v2
// 70-weight API; the v1 63-weight API is not enabled). The support
// flag is the *visual* one (the face cameras); audio face tracking
// (microphone-inferred motion) is never enabled and never queried.
//
// Same honesty rules as the probe (xr_probe.h): a result returns a
// kind, never crashes, and never invents a native result code.
// has_xr_result is 1 only when a real OpenXR call produced the
// code; has_vk_result is 1 only when a real Vulkan call produced
// it. A failure that is this code's own check (no suitable queue
// family, Vulkan version outside the runtime's range, a missing
// extension) carries no code at all.
//
// One session at a time: the native state is a single static
// SessionState. attach() while attached returns kError
// ("already attached") — never a second instance, never a leak.
// detach() ends the session first if begun, then destroys
// session / Vulkan device / Vulkan instance / OpenXR instance in
// reverse order and resets the state, so a failed attach leaves
// nothing behind. All four entry points are safe to call in any
// order; calls that make no sense in the current state (begin
// without attach, end without begin) return kError with a reason.
#pragma once

#include <cstdint>
#include <string>
#include <vector>

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// The session-handle accessor below needs the OpenXR types, and
// the Vulkan-handles accessor needs the Vk* types; both are only
// declared in the real build, and any translation unit that
// includes this header in the real build has the SDK headers on
// its include path (see hidden_files/verify.sh / CMakeLists.txt).
// The Vulkan header comes first so the Vk* types are declared
// before the struct that uses them — no includer has to remember
// to include it first.
#include <vulkan/vulkan.h>
#include <openxr/openxr.h>
#endif

namespace lpquest {

enum class AttachKind : int32_t {
    kAttached = 0,
    kAbsent = 1,         // no runtime answered, or no HMD system
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // runtime answered but the attach failed
};

struct AttachResult {
    AttachKind kind = AttachKind::kAbsent;
    std::string runtime_name;  // set only for kAttached
    std::string system_name;   // headset/system name, only for kAttached
    std::string reason;        // human text for absent / missing / error
    bool has_xr_result = false;
    int32_t xr_result = 0;
    bool has_vk_result = false;
    int32_t vk_result = 0;
    // M3 capture facts (docs/M3-CAPTURE.md): meaningful only for
    // kAttached with capture_known true. The *_enabled flags say
    // which capture extensions this instance enabled (only ones
    // the runtime enumerated); the *_supported flags are the
    // runtime's system-properties answers for the enabled ones.
    // capture_known false means the attach never reached the
    // system-properties query — the flags are unreported, never
    // false-by-default, and the Kotlin side reads them as null.
    bool capture_known = false;
    bool eye_gaze_enabled = false;
    bool hand_tracking_enabled = false;
    bool body_tracking_enabled = false;
    bool face_tracking_enabled = false;
    bool eye_gaze_supported = false;
    bool hand_tracking_supported = false;
    bool body_tracking_supported = false;
    bool face_tracking_supported = false;
};

// The capture extensions the M3 attach enables (plain strings so
// the JNI layer and the Kotlin side can compare without depending
// on the SDK headers — same shape as xr_probe.h's
// kEyeGazeExtensionName).
inline const char* kCaptureEyeGazeExtensionName =
    "XR_EXT_eye_gaze_interaction";
inline const char* kCaptureHandTrackingExtensionName =
    "XR_EXT_hand_tracking";
inline const char* kCaptureBodyTrackingExtensionName =
    "XR_FB_body_tracking";
inline const char* kCaptureFaceTrackingExtensionName =
    "XR_FB_face_tracking2";

// The attach's extension-selection rule, pure and host-testable:
// the capture extensions from the pinned list above that appear
// in `enumerated`, in pinned order (eye gaze, hand tracking, body
// tracking, face tracking). An extension the runtime did not enumerate is never
// enabled — and never claimed. No OpenXR dependency, so the host
// test calls it in both builds.
std::vector<std::string> select_capture_extensions(
    const std::vector<std::string>& enumerated);

// A begin/end/detach call result: kind is kAttached on success
// (the session is in the requested state) and kError otherwise,
// with the same code rules as AttachResult.
struct SessionCallResult {
    AttachKind kind = AttachKind::kError;
    std::string reason;
    bool has_xr_result = false;
    int32_t xr_result = 0;
    bool has_vk_result = false;
    int32_t vk_result = 0;
};

// Creates the instance + Vulkan graphics + session (PRIMARY_STEREO
// is only bound at begin). With LINKPOINT_QUEST_HAVE_OPENXR this
// runs the real attach; without the SDK it returns the honest
// shipped-stub answer: kLoaderMissing, no code. Never throws.
AttachResult attach_xr_session();

// Begins the attached session (XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO).
// Requires attach() first; a second begin without an end is an error.
SessionCallResult begin_xr_session();

// Ends a begun session. Requires begin() first.
SessionCallResult end_xr_session();

// Destroys the session and everything attach() created (ending it
// first if begun). Safe to call when nothing is attached — that is
// a success with an empty reason, not an error.
SessionCallResult detach_xr_session();

// Whether a session is currently attached (for the host test and
// for the JNI layer's own bookkeeping; the Kotlin side does not
// depend on it).
bool xr_session_attached();

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// The attached session's handles, for the modules that borrow the
// session (the swapchain module creates against it; the frame loop
// step will wait/locate against it). All three are null/zero when
// nothing is attached. The session module keeps owning the
// lifetime — borrowers never destroy these handles.
struct XrSessionHandles {
    XrInstance instance = XR_NULL_HANDLE;
    XrSystemId system_id = XR_NULL_SYSTEM_ID;
    XrSession session = XR_NULL_HANDLE;
};

XrSessionHandles xr_session_handles();

// The attached session's Vulkan handles, for the module that copies
// into the swapchain images (xr_copy.cpp): the copy runs on this
// device + queue — the same device the swapchain images belong to,
// which is the whole point (two devices never share a VkImage).
// All handles are null/zero when nothing is attached. The session
// module keeps owning the lifetime — borrowers never destroy these
// handles, and never submit work after detach.
struct XrVulkanHandles {
    VkInstance instance = VK_NULL_HANDLE;
    VkPhysicalDevice physical_device = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    uint32_t queue_family_index = 0;
    VkQueue queue = VK_NULL_HANDLE;
};

XrVulkanHandles xr_session_vulkan_handles();

// The capture facts from the last attach (docs/M3-CAPTURE.md):
// which capture extensions the instance enabled + the runtime's
// system-properties support flags. All false when nothing is
// attached or the attach never reported capture facts. The
// sampler (xr_sample.cpp) reads these to decide which sources to
// set up — the attach is the one place that knows them.
struct XrCaptureFacts {
    bool known = false;
    bool eye_gaze_enabled = false;
    bool hand_tracking_enabled = false;
    bool body_tracking_enabled = false;
    bool face_tracking_enabled = false;
    bool eye_gaze_supported = false;
    bool hand_tracking_supported = false;
    bool body_tracking_supported = false;
    bool face_tracking_supported = false;
};

XrCaptureFacts xr_session_capture_facts();
#endif

}  // namespace lpquest
