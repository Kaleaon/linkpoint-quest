// xr_quad.h — native OpenXR quad-layer swapchain for linkpoint-quest.
//
// M2 step: the login panel's swapchain — one swapchain for the VR
// panel (XrCompositionLayerQuad) that shows the login form inside
// the headset. The Kotlin side (VrPanel.kt) owns the panel's
// placement + show / hide state machine; this module owns the
// swapchain, the acquire / fill / release cycle, and the
// placeholder pixels the panel shows when no live form pixels
// are supplied (M4 step 4 fills it with the live form's pixels
// instead — see docs/M4-TOUCH-LOCOMOTION.md).
//
// Same honesty rules as the probe / session / swapchain / copy /
// frame modules: a result returns a kind, never crashes, and never
// invents a native result code. has_xr_result is 1 only when a
// real OpenXR call produced the code; has_vk_result is 1 only when
// a real Vulkan call produced the code. A failure that is this
// code's own check (no session attached, no quad swapchain, an
// out-of-range image index, an image already acquired) carries no
// code at all.
//
// One quad swapchain at a time: the native state is a single
// static QuadState in xr_quad.cpp, bound to the session from
// xr_session.h. create() while created returns kError ("already
// created") — never a second swapchain. destroy() is safe to call
// when nothing is created (a success, not an error), and the
// session's own cleanup destroys the quad swapchain first if it is
// still there, so a live swapchain can never outlive its session.
// acquire_fill_release_quad_image() acquires the next image, waits
// for it (bounded 1 s), fills it with the placeholder pixels, and
// releases it — one call, so the image the frame loop's layer
// references is already released before xrEndFrame (the spec
// requires release before end, and the projection path releases
// the same way). A failed wait or fill still releases the image,
// so a failed frame can never wedge the next acquire.
// All entry points are safe to call in any order.
#pragma once

#include <cstdint>
#include <string>

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// The XrSwapchainHandle accessor below needs the OpenXR types;
// declared in the real build only, and any translation unit that
// includes this header in the real build has the SDK headers on
// its include path (see hidden_files/verify.sh / CMakeLists.txt).
#include <openxr/openxr.h>
#endif

namespace lpquest {

enum class QuadKind : int32_t {
    kCreated = 0,
    kAbsent = 1,         // no session attached to create against
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // runtime answered but the create / call failed
};

// The one quad swapchain: the requested pixel size, the format
// native code picked from the runtime's enumerated list (R8G8B8A8_SRGB,
// then B8G8R8A8_SRGB, then the runtime's first offer — never
// invented), and how many images the runtime gave us.
struct QuadView {
    uint32_t width = 0;
    uint32_t height = 0;
    int64_t format = 0;
    uint32_t image_count = 0;
};

struct QuadResult {
    QuadKind kind = QuadKind::kAbsent;
    QuadView view;       // only for kCreated
    std::string reason;  // human text for absent / missing / error
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// An acquire-fill-release / destroy call result: kind is kCreated
// on success (the swapchain is in the requested state) and kError
// otherwise, with the same code rules as QuadResult. image_index
// is the acquired image's index for a successful acquire, -1
// otherwise.
struct QuadCallResult {
    QuadKind kind = QuadKind::kError;
    std::string reason;
    int32_t image_index = -1;
    bool has_xr_result = false;
    int32_t xr_result = 0;
    bool has_vk_result = false;
    int32_t vk_result = 0;
};

// Creates the quad swapchain on the attached session, at the
// requested pixel size (the panel's size — VrPanelGeometry's
// pixelWidth / pixelHeight). With LINKPOINT_QUEST_HAVE_OPENXR this
// runs the real create; without the SDK it returns the honest
// shipped-stub answer: kLoaderMissing, no code. Requires an
// attached session; a failed create leaves nothing behind. The
// swapchain is created with COLOR_ATTACHMENT + TRANSFER_DST usage:
// the panel pixels are uploaded into the image (the copy step's
// staging pattern), and the runtime composites it as a colour
// layer. Never throws.
QuadResult create_xr_quad_swapchain(uint32_t width, uint32_t height);

// Acquires the next quad image, waits for it (bounded 1 s),
// fills it with the placeholder panel pixels, and releases it —
// one call, so the layer the frame loop submits never holds an
// unreleased image. A failed wait or fill still releases the
// image. Requires a created quad swapchain. Never throws.
QuadCallResult acquire_fill_release_quad_image();

// Acquires the next quad image, waits for it (bounded 1 s),
// fills it with the caller's RGBA8 pixels (width × height × 4,
// top row first — the live login form's, M4 step 4), and releases
// it — the same one-call discipline as the placeholder entry.
// [pixels] must hold exactly width × height × 4 bytes for the
// created swapchain's size; a null pointer means the placeholder
// (the entry above calls this with null), a wrong size is an
// error, never a torn upload. Requires a created quad swapchain.
// Never throws.
QuadCallResult acquire_fill_release_quad_image_with_pixels(
    const uint8_t* pixels, size_t size);

// Destroys the quad swapchain (and its fill state — the staging
// buffer + command pool + fence on the session's Vulkan device).
// Safe to call when nothing is created — that is a success with an
// empty reason, not an error. Also called by the session cleanup,
// so the swapchain never outlives its session. Never throws.
QuadCallResult destroy_xr_quad_swapchain();

// The quad swapchain's facts (pixel size + chosen format + image
// count), for the frame loop's endFrame validation: the layer
// checks the request against these, never against a number the
// caller invented. !ok when no quad swapchain is created, with a
// reason. Never throws. The stub build answers !ok with the
// loader-missing reason.
struct QuadViewFacts {
    bool ok = false;
    QuadView view;
    std::string reason;
};

QuadViewFacts xr_quad_view();

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// The quad swapchain handle, for the frame loop step's endFrame
// layer: xrEndFrame submits the swapchain, not the VkImage. The
// handle is stable for the swapchain's lifetime; the frame loop
// never destroys it or hands it to anything that would take
// ownership — the runtime owns the swapchain. !ok when no quad
// swapchain is created, with a reason. Never throws.
struct XrQuadSwapchainHandle {
    bool ok = false;
    XrSwapchain handle = XR_NULL_HANDLE;
    std::string reason;
};

XrQuadSwapchainHandle xr_quad_swapchain_handle();
#endif

// Whether a quad swapchain is currently created (for the host test
// and for the JNI layer's own bookkeeping; the Kotlin side does
// not depend on it).
bool xr_quad_created();

// The placeholder panel pixels, pure (no runtime, no device, no
// session), so the host test covers them fully: a vertical dark
// gradient, an accent border, and "LINKPOINT" over "LOGIN" in a
// 5x7 bitmap font. RGBA8, tightly packed, row-major, top row
// first — the same convention as the copy step's pixels, so the
// upload swizzles R<->B for a BGRA runtime exactly like the copy
// does. dst must hold width * height * 4 bytes; width and height
// must be positive. The text is drawn only when the panel is big
// enough to hold it (at least 340x300 — the default 1024x512 is);
// a smaller panel still gets the gradient + border.
void quad_panel_pixels(uint32_t width, uint32_t height, uint8_t* dst);

// Whether the quad upload supports this destination format at all
// (the same two sRGB 8-bit formats the copy supports — the
// swapchain picker only ever picks those two or the runtime's
// first offer, and a first offer outside them is a create-time
// error, never a format this code invents a conversion for).
bool quad_format_supported(int64_t dst_format);

}  // namespace lpquest
