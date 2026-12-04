// xr_swapchain.cpp — see xr_swapchain.h. Two builds:
//
//  * LINKPOINT_QUEST_HAVE_OPENXR: real swapchains against the
//    OpenXR loader (SDK 1.1.65, the pin in docs/SEAM.md). One
//    swapchain per PRIMARY_STEREO view, format picked from the
//    runtime's enumerated list (R8G8B8A8_SRGB, then B8G8R8A8_SRGB,
//    then the runtime's first offer — never invented), images
//    enumerated as XrSwapchainImageVulkanKHR for the Filament
//    renderer step. Written against the OpenXR 1.x spec and
//    UNVERIFIED-ON-DEVICE until it runs on a Quest.
//  * otherwise: the honest no-runtime stub — create answers
//    kLoaderMissing, acquire/wait/release answer kError, destroy
//    succeeds (nothing was ever created).
//
// The swapchains borrow the session from xr_session.cpp (via
// xr_session_handles()); the session module owns the session
// lifetime, and its cleanup destroys the swapchains first, so a
// live swapchain can never outlive its session.
#include "xr_swapchain.h"

#include "xr_session.h"

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// XR_USE_GRAPHICS_API_VULKAN must be defined before
// openxr_platform.h: XrSwapchainImageVulkanKHR lives behind that
// guard. The Vulkan header comes first so the VkFormat values are
// declared.
#define XR_USE_GRAPHICS_API_VULKAN
#include <vulkan/vulkan.h>
#include <openxr/openxr.h>
#include <openxr/openxr_platform.h>

#include <vector>
#endif

namespace lpquest {

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// The one created swapchain set. All handles start empty;
// cleanup destroys in reverse creation order, guarded per handle.
struct SwapchainState {
    std::vector<XrSwapchain> swapchains;
    std::vector<std::vector<XrSwapchainImageVulkanKHR>> images;
    std::vector<int32_t> acquired;  // per view, -1 when no image is out
    std::vector<SwapchainView> views;
};

SwapchainState g_swapchains;

// Destroys every swapchain and resets the state. Safe to call on
// a half-built state (a failed create) and on an empty one.
void cleanup_swapchains() {
    for (XrSwapchain sc : g_swapchains.swapchains) {
        if (sc != XR_NULL_HANDLE) {
            xrDestroySwapchain(sc);
        }
    }
    g_swapchains.swapchains.clear();
    g_swapchains.images.clear();
    g_swapchains.acquired.clear();
    g_swapchains.views.clear();
}

SwapchainResult error_result(const std::string& reason) {
    SwapchainResult out;
    out.kind = SwapchainKind::kError;
    out.reason = reason;
    return out;
}

SwapchainResult xr_error_result(const std::string& reason, XrResult rc) {
    SwapchainResult out = error_result(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

// A runtime that died between attach and create answers with a
// runtime code; that is Absent, not a generic Error — the same
// mapping the attach uses.
SwapchainResult runtime_result(const std::string& reason, XrResult rc) {
    SwapchainResult out;
    out.kind = (rc == XR_ERROR_RUNTIME_UNAVAILABLE ||
                rc == XR_ERROR_RUNTIME_FAILURE)
                   ? SwapchainKind::kAbsent
                   : SwapchainKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

SwapchainCallResult call_error(const std::string& reason) {
    SwapchainCallResult out;
    out.kind = SwapchainKind::kError;
    out.reason = reason;
    return out;
}

SwapchainCallResult call_xr_error(const std::string& reason, XrResult rc) {
    SwapchainCallResult out = call_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

// The runtime's format list, best first: sRGB 8-bit RGBA, then
// sRGB 8-bit BGRA, then whatever the runtime offered first. The
// format is always one the runtime enumerated — never invented.
int64_t pick_format(const std::vector<int64_t>& formats) {
    for (int64_t format : formats) {
        if (format == static_cast<int64_t>(VK_FORMAT_R8G8B8A8_SRGB)) {
            return format;
        }
    }
    for (int64_t format : formats) {
        if (format == static_cast<int64_t>(VK_FORMAT_B8G8R8A8_SRGB)) {
            return format;
        }
    }
    return formats[0];
}

}  // namespace

SwapchainResult create_xr_swapchains() {
    if (!g_swapchains.swapchains.empty()) {
        return error_result("Swapchains are already created");
    }
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return error_result("No OpenXR session attached — attach first");
    }

    // 1. The runtime's PRIMARY_STEREO views: recommended size +
    // sample count per view. The view count is whatever the
    // runtime reports (stereo is 2); never hardcoded.
    uint32_t view_count = 0;
    XrResult rc = xrEnumerateViewConfigurationViews(
        handles.instance, handles.system_id,
        XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO, 0, &view_count, nullptr);
    if (XR_FAILED(rc)) {
        return runtime_result(
            "xrEnumerateViewConfigurationViews failed", rc);
    }
    if (view_count == 0) {
        return error_result("Runtime reports no PRIMARY_STEREO views");
    }
    std::vector<XrViewConfigurationView> views(
        view_count, {XR_TYPE_VIEW_CONFIGURATION_VIEW});
    rc = xrEnumerateViewConfigurationViews(
        handles.instance, handles.system_id,
        XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO, view_count, &view_count,
        views.data());
    if (XR_FAILED(rc)) {
        return runtime_result(
            "xrEnumerateViewConfigurationViews failed", rc);
    }

    // 2. The runtime's swapchain formats; pick from its list.
    uint32_t format_count = 0;
    rc = xrEnumerateSwapchainFormats(handles.session, 0, &format_count,
                                     nullptr);
    if (XR_FAILED(rc)) {
        return runtime_result("xrEnumerateSwapchainFormats failed", rc);
    }
    if (format_count == 0) {
        return error_result("Runtime offers no swapchain formats");
    }
    std::vector<int64_t> formats(format_count);
    rc = xrEnumerateSwapchainFormats(handles.session, format_count,
                                     &format_count, formats.data());
    if (XR_FAILED(rc)) {
        return runtime_result("xrEnumerateSwapchainFormats failed", rc);
    }
    const int64_t format = pick_format(formats);

    // 3. One swapchain per view, at the runtime's recommended size
    // and sample count. Colour attachment only: the renderer draws
    // into these images; nothing here samples them.
    for (uint32_t i = 0; i < view_count; ++i) {
        XrSwapchainCreateInfo create_info{XR_TYPE_SWAPCHAIN_CREATE_INFO};
        create_info.usageFlags = XR_SWAPCHAIN_USAGE_COLOR_ATTACHMENT_BIT;
        create_info.format = format;
        create_info.sampleCount = views[i].recommendedSwapchainSampleCount;
        create_info.width = views[i].recommendedImageRectWidth;
        create_info.height = views[i].recommendedImageRectHeight;
        create_info.faceCount = 1;
        create_info.arraySize = 1;
        create_info.mipCount = 1;
        XrSwapchain swapchain = XR_NULL_HANDLE;
        rc = xrCreateSwapchain(handles.session, &create_info, &swapchain);
        if (XR_FAILED(rc)) {
            SwapchainResult out =
                xr_error_result("xrCreateSwapchain failed", rc);
            cleanup_swapchains();
            return out;
        }
        g_swapchains.swapchains.push_back(swapchain);

        // 4. The swapchain's images (Vulkan handles the Filament
        // renderer step copies into — see
        // xr_swapchain_image_handle() and docs/M2-FILAMENT.md:
        // Filament 1.81.0 documents no VkImage import, so the
        // renderer draws into its own offscreen targets and a
        // native copy lands the pixels). The count is reported;
        // the handles stay native — Kotlin sees counts, indices,
        // and the handle value for the copy.
        uint32_t image_count = 0;
        rc = xrEnumerateSwapchainImages(swapchain, 0, &image_count, nullptr);
        if (XR_FAILED(rc) || image_count == 0) {
            SwapchainResult out = XR_SUCCEEDED(rc)
                ? error_result(
                      "xrEnumerateSwapchainImages returned no images")
                : xr_error_result("xrEnumerateSwapchainImages failed", rc);
            cleanup_swapchains();
            return out;
        }
        std::vector<XrSwapchainImageVulkanKHR> images(
            image_count, {XR_TYPE_SWAPCHAIN_IMAGE_VULKAN_KHR});
        rc = xrEnumerateSwapchainImages(
            swapchain, image_count, &image_count,
            reinterpret_cast<XrSwapchainImageBaseHeader*>(images.data()));
        if (XR_FAILED(rc)) {
            SwapchainResult out =
                xr_error_result("xrEnumerateSwapchainImages failed", rc);
            cleanup_swapchains();
            return out;
        }
        g_swapchains.images.push_back(std::move(images));
        g_swapchains.acquired.push_back(-1);
        SwapchainView view;
        view.width = views[i].recommendedImageRectWidth;
        view.height = views[i].recommendedImageRectHeight;
        view.format = format;
        view.image_count = image_count;
        g_swapchains.views.push_back(view);
    }

    SwapchainResult out;
    out.kind = SwapchainKind::kCreated;
    out.views = g_swapchains.views;
    return out;
}

SwapchainCallResult acquire_xr_swapchain_image(uint32_t view_index) {
    if (g_swapchains.swapchains.empty()) {
        return call_error("No swapchains created — create first");
    }
    if (view_index >= g_swapchains.swapchains.size()) {
        return call_error("Swapchain view index out of range");
    }
    if (g_swapchains.acquired[view_index] >= 0) {
        return call_error(
            "Swapchain image already acquired for this view — release first");
    }
    XrSwapchainImageAcquireInfo acquire_info{
        XR_TYPE_SWAPCHAIN_IMAGE_ACQUIRE_INFO};
    uint32_t index = 0;
    const XrResult rc = xrAcquireSwapchainImage(
        g_swapchains.swapchains[view_index], &acquire_info, &index);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrAcquireSwapchainImage failed", rc);
    }
    g_swapchains.acquired[view_index] = static_cast<int32_t>(index);
    SwapchainCallResult out;
    out.kind = SwapchainKind::kCreated;
    out.image_index = static_cast<int32_t>(index);
    return out;
}

SwapchainCallResult wait_xr_swapchain_image(uint32_t view_index) {
    if (g_swapchains.swapchains.empty()) {
        return call_error("No swapchains created — create first");
    }
    if (view_index >= g_swapchains.swapchains.size()) {
        return call_error("Swapchain view index out of range");
    }
    if (g_swapchains.acquired[view_index] < 0) {
        return call_error(
            "No swapchain image acquired for this view — acquire first");
    }
    // Bounded wait (1 s): a stuck runtime must not stall the frame
    // loop forever. A timeout is an error with the real code, and
    // the image stays acquired — the caller still releases it.
    XrSwapchainImageWaitInfo wait_info{XR_TYPE_SWAPCHAIN_IMAGE_WAIT_INFO};
    wait_info.timeout = 1000000000;
    const XrResult rc = xrWaitSwapchainImage(
        g_swapchains.swapchains[view_index], &wait_info);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrWaitSwapchainImage failed", rc);
    }
    SwapchainCallResult out;
    out.kind = SwapchainKind::kCreated;
    return out;
}

SwapchainCallResult release_xr_swapchain_image(uint32_t view_index) {
    if (g_swapchains.swapchains.empty()) {
        return call_error("No swapchains created — create first");
    }
    if (view_index >= g_swapchains.swapchains.size()) {
        return call_error("Swapchain view index out of range");
    }
    if (g_swapchains.acquired[view_index] < 0) {
        return call_error(
            "No swapchain image acquired for this view — acquire first");
    }
    XrSwapchainImageReleaseInfo release_info{
        XR_TYPE_SWAPCHAIN_IMAGE_RELEASE_INFO};
    const XrResult rc = xrReleaseSwapchainImage(
        g_swapchains.swapchains[view_index], &release_info);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrReleaseSwapchainImage failed", rc);
    }
    g_swapchains.acquired[view_index] = -1;
    SwapchainCallResult out;
    out.kind = SwapchainKind::kCreated;
    return out;
}

SwapchainCallResult destroy_xr_swapchains() {
    if (g_swapchains.swapchains.empty()) {
        SwapchainCallResult out;
        out.kind = SwapchainKind::kCreated;  // nothing created: nothing to do
        return out;
    }
    // Destroy every swapchain even if one fails; the first failure
    // is reported with its real code, not hidden, and the local
    // state is cleared either way.
    XrResult first_failure = XR_SUCCESS;
    for (XrSwapchain sc : g_swapchains.swapchains) {
        if (sc != XR_NULL_HANDLE) {
            const XrResult rc = xrDestroySwapchain(sc);
            if (XR_FAILED(rc) && XR_SUCCEEDED(first_failure)) {
                first_failure = rc;
            }
        }
    }
    cleanup_swapchains();
    if (XR_FAILED(first_failure)) {
        return call_xr_error("xrDestroySwapchain failed", first_failure);
    }
    SwapchainCallResult out;
    out.kind = SwapchainKind::kCreated;
    return out;
}

bool xr_swapchains_created() {
    return !g_swapchains.swapchains.empty();
}

SwapchainViewFacts xr_swapchain_view(uint32_t view_index) {
    SwapchainViewFacts out;
    if (g_swapchains.swapchains.empty()) {
        out.reason = "No swapchains created — create first";
        return out;
    }
    if (view_index >= g_swapchains.views.size()) {
        out.reason = "Swapchain view index out of range";
        return out;
    }
    out.ok = true;
    out.view = g_swapchains.views[view_index];
    return out;
}

SwapchainImageHandle xr_swapchain_image_handle(uint32_t view_index,
                                               uint32_t image_index) {
    SwapchainImageHandle out;
    if (g_swapchains.swapchains.empty()) {
        out.reason = "No swapchains created — create first";
        return out;
    }
    if (view_index >= g_swapchains.images.size()) {
        out.reason = "Swapchain view index out of range";
        return out;
    }
    if (image_index >= g_swapchains.images[view_index].size()) {
        out.reason = "Swapchain image index out of range";
        return out;
    }
    const VkImage image =
        g_swapchains.images[view_index][image_index].image;
    if (image == VK_NULL_HANDLE) {
        out.reason = "Runtime reported a null VkImage for this swapchain image";
        return out;
    }
    out.ok = true;
    // VkImage is a dispatchable handle (a pointer type), so the
    // integer cast is a reinterpret, not a static cast.
    out.handle = reinterpret_cast<uint64_t>(image);
    return out;
}

XrSwapchainHandle xr_swapchain_handle(uint32_t view_index) {
    XrSwapchainHandle out;
    if (g_swapchains.swapchains.empty()) {
        out.reason = "No swapchains created — create first";
        return out;
    }
    if (view_index >= g_swapchains.swapchains.size()) {
        out.reason = "Swapchain view index out of range";
        return out;
    }
    const XrSwapchain swapchain = g_swapchains.swapchains[view_index];
    if (swapchain == XR_NULL_HANDLE) {
        out.reason = "Runtime reported a null swapchain for this view";
        return out;
    }
    out.ok = true;
    out.handle = swapchain;
    return out;
}

#else  // no OpenXR SDK at build time

SwapchainResult create_xr_swapchains() {
    SwapchainResult out;
    out.kind = SwapchainKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no swapchains on this build";
    out.has_xr_result = false;
    return out;
}

SwapchainCallResult acquire_xr_swapchain_image(uint32_t /* view_index */) {
    SwapchainCallResult out;
    out.kind = SwapchainKind::kError;
    out.reason =
        "No swapchains created — the loader stub never creates them";
    return out;
}

SwapchainCallResult wait_xr_swapchain_image(uint32_t /* view_index */) {
    SwapchainCallResult out;
    out.kind = SwapchainKind::kError;
    out.reason =
        "No swapchains created — the loader stub never creates them";
    return out;
}

SwapchainCallResult release_xr_swapchain_image(uint32_t /* view_index */) {
    SwapchainCallResult out;
    out.kind = SwapchainKind::kError;
    out.reason =
        "No swapchains created — the loader stub never creates them";
    return out;
}

SwapchainCallResult destroy_xr_swapchains() {
    SwapchainCallResult out;
    out.kind = SwapchainKind::kCreated;  // stub: nothing was ever created
    return out;
}

SwapchainImageHandle xr_swapchain_image_handle(uint32_t /* view_index */,
                                               uint32_t /* image_index */) {
    SwapchainImageHandle out;
    out.reason =
        "No swapchains created — the loader stub never creates them";
    return out;
}

SwapchainViewFacts xr_swapchain_view(uint32_t /* view_index */) {
    SwapchainViewFacts out;
    out.reason =
        "No swapchains created — the loader stub never creates them";
    return out;
}
bool xr_swapchains_created() { return false; }

#endif

}  // namespace lpquest
