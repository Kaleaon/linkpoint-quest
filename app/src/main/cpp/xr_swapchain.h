// xr_swapchain.h — native OpenXR swapchains for linkpoint-quest.
//
// M2 step: after the session attach, one swapchain per view of the
// PRIMARY_STEREO view configuration, with acquire / wait / release
// around the stereo frame driver's per-eye renders. The Filament
// renderer (next M2 step) copies into the swapchain images — see
// xr_swapchain_image_handle() and docs/M2-FILAMENT.md for why it
// copies instead of importing them. This step only creates the
// swapchains and drives the acquire/wait/release cycle.
//
// Same honesty rules as the probe and the session attach
// (xr_probe.h / xr_session.h): a result returns a kind, never
// crashes, and never invents a native result code. has_xr_result
// is 1 only when a real OpenXR call produced the code. A failure
// that is this code's own check (no session attached, no usable
// format, a view index out of range, an image already acquired)
// carries no code at all.
//
// One swapchain set at a time: the native state is a single static
// SwapchainState in xr_swapchain.cpp, bound to the session from
// xr_session.h. create() while created returns kError ("already
// created") — never a second set. destroy() is safe to call when
// nothing is created (a success, not an error), and the session's
// own cleanup destroys the swapchains first if they are still
// there, so a live swapchain can never outlive its session.
// Acquire / wait / release need a created set and a valid view
// index; acquire on a view whose image is already out is an error
// (release first), and a wait timeout keeps the image acquired —
// the caller must still release it.
// All entry points are safe to call in any order.
#pragma once

#include <cstdint>
#include <string>
#include <vector>

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// The XrSwapchainHandle accessor below needs the OpenXR types;
// declared in the real build only, and any translation unit that
// includes this header in the real build has the SDK headers on
// its include path (see hidden_files/verify.sh / CMakeLists.txt).
#include <openxr/openxr.h>
#endif

namespace lpquest {

enum class SwapchainKind : int32_t {
    kCreated = 0,
    kAbsent = 1,         // no session attached to create against
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // runtime answered but the create / call failed
};

// One view's swapchain: the recommended image size from the
// runtime's view configuration, the chosen format, and how many
// images the runtime gave us. format is the raw XrSwapchain
// format (a VkFormat value, e.g. 100 for R8G8B8A8_SRGB); it is
// never a value this code invented — it comes from the runtime's
// enumerated list, preferring R8G8B8A8_SRGB, then B8G8R8A8_SRGB,
// then the runtime's first offered format.
struct SwapchainView {
    uint32_t width = 0;
    uint32_t height = 0;
    int64_t format = 0;
    uint32_t image_count = 0;
};

struct SwapchainResult {
    SwapchainKind kind = SwapchainKind::kAbsent;
    std::vector<SwapchainView> views;  // one per view, only for kCreated
    std::string reason;                // human text for absent / missing / error
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// An acquire / wait / release / destroy call result: kind is
// kCreated on success (the swapchain is in the requested state)
// and kError otherwise, with the same code rules as
// SwapchainResult. image_index is the acquired image's index for
// a successful acquire, -1 otherwise.
struct SwapchainCallResult {
    SwapchainKind kind = SwapchainKind::kError;
    std::string reason;
    int32_t image_index = -1;
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// Creates one swapchain per PRIMARY_STEREO view on the attached
// session. With LINKPOINT_QUEST_HAVE_OPENXR this runs the real
// create; without the SDK it returns the honest shipped-stub
// answer: kLoaderMissing, no code. Requires an attached session;
// a failed create leaves nothing behind. Never throws.
SwapchainResult create_xr_swapchains();

// Acquires the next image for one view's swapchain. The image
// stays acquired until release_xr_swapchain_image() — acquiring
// the same view again first is an error.
SwapchainCallResult acquire_xr_swapchain_image(uint32_t view_index);

// Waits for the acquired image of one view to be available to
// render into (bounded wait: 1 s). A timeout is an error with the
// real XR_TIMEOUT_EXPIRED code, and the image stays acquired —
// release it anyway. Requires an acquired image for the view.
SwapchainCallResult wait_xr_swapchain_image(uint32_t view_index);

// Releases one view's acquired image back to the runtime.
// Requires an acquired image for the view.
SwapchainCallResult release_xr_swapchain_image(uint32_t view_index);

// Destroys the swapchains (all views). Safe to call when nothing
// is created — that is a success with an empty reason, not an
// error. Also called by the session cleanup, so swapchains never
// outlive their session.
SwapchainCallResult destroy_xr_swapchains();

// One swapchain image's native Vulkan handle, for the Filament
// renderer step's copy into the runtime's image. The handle is
// stable for the swapchain's lifetime; it does NOT require the
// image to be currently acquired — the caller acquires first and
// passes the index it got. The handle is the raw VkImage value
// (never 0 for a real image); 0 means "no handle" (no swapchains
// created, or the view / image index is out of range). The
// renderer never takes ownership: the runtime owns the image and
// destroys it with the swapchain.
struct SwapchainImageHandle {
    bool ok = false;
    uint64_t handle = 0;  // VkImage, 0 when !ok
    std::string reason;   // human text when !ok
};

// The VkImage handle of one enumerated swapchain image. Never
// throws. The stub build (no OpenXR SDK) answers !ok with the
// loader-missing reason.
SwapchainImageHandle xr_swapchain_image_handle(uint32_t view_index,
                                               uint32_t image_index);

// One view's swapchain facts (recommended size + chosen format +
// image count), for the copy step's validation: the copy checks the
// request against these, never against a number the caller
// invented. !ok when no swapchains are created or the view index
// is out of range, with a reason. Never throws. The stub build
// answers !ok with the loader-missing reason.
struct SwapchainViewFacts {
    bool ok = false;
    SwapchainView view;
    std::string reason;
};

SwapchainViewFacts xr_swapchain_view(uint32_t view_index);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// One view's swapchain handle, for the frame loop step's endFrame
// layer: xrEndFrame submits the swapchain, not the VkImage (the
// copy step uses the image handle instead). The handle is stable
// for the swapchain's lifetime; the frame loop never destroys it
// or hands it to anything that would take ownership — the runtime
// owns the swapchain. !ok when no swapchains are created or the
// view index is out of range, with a reason. Never throws.
struct XrSwapchainHandle {
    bool ok = false;
    XrSwapchain handle = XR_NULL_HANDLE;
    std::string reason;
};

XrSwapchainHandle xr_swapchain_handle(uint32_t view_index);
#endif

// Whether a swapchain set is currently created (for the host test
// and for the JNI layer's own bookkeeping; the Kotlin side does
// not depend on it).
bool xr_swapchains_created();

}  // namespace lpquest
