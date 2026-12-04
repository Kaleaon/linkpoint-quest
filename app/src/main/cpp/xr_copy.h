// xr_copy.h — native copy from Filament's offscreen targets into the
// acquired OpenXR swapchain images, for linkpoint-quest.
//
// M2 step: the Filament renderer draws into its own offscreen
// targets (Filament 1.81.0 documents no Vulkan path for rendering
// into a runtime-owned VkImage — see docs/M2-FILAMENT.md), so the
// pixels cross devices through a host staging buffer: the Kotlin
// side reads the target back with Renderer.readPixels into a direct
// ByteBuffer, and this module uploads the bytes into the acquired
// swapchain image on the XR session's Vulkan device (layout
// transitions + vkCmdCopyBufferToImage, R<->B swizzle when the
// runtime picked B8G8R8A8_SRGB). Two devices never share a VkImage
// directly — the staging buffer is the crossing, and it is also why
// this copy is the interim path: a zero-copy Filament-on-the-XR-device
// step replaces it later (docs/M2-COPY.md).
//
// Same honesty rules as the probe / session / swapchain modules
// (xr_probe.h / xr_session.h / xr_swapchain.h): a result returns a
// kind, never crashes, and never invents a native result code.
// has_vk_result is 1 only when a real Vulkan call produced the
// code. A failure that is this code's own check (no session
// attached, no swapchains, an out-of-range view / image, an extent
// or format mismatch, an unsupported format) carries no code at
// all.
//
// One copy state at a time: the native state is a single static
// CopyState in xr_copy.cpp — command pool + staging buffer +
// command buffer + fence, all on the session's Vulkan device,
// recreated when the extent changes. destroy_xr_copy() frees it;
// the session cleanup calls it before vkDestroyDevice, so the copy
// state can never outlive the device it was created on. All entry
// points are safe to call in any order.
#pragma once

#include <cstdint>
#include <string>

#include "xr_swapchain.h"

namespace lpquest {

enum class CopyKind : int32_t {
    kCopied = 0,
    kAbsent = 1,         // no session attached / no swapchains created
    kLoaderMissing = 2,  // built without the OpenXR SDK
    kError = 3,          // the copy failed (validation or a Vulkan call)
};

struct CopyResult {
    CopyKind kind = CopyKind::kAbsent;
    std::string reason;  // human text for absent / missing / error
    bool has_vk_result = false;
    int32_t vk_result = 0;
};

// The two swapchain formats this copy supports, as VkFormat values
// (Vulkan 1.1, fixed by the spec — the real build static-asserts
// them against the header). The swapchain module picks from the
// runtime's list in this order, so these are the only two formats
// a created set can carry; anything else is a caller bug, never a
// format this code invents a conversion for.
constexpr int64_t kCopyFormatRgbaSrgb = 43;  // VK_FORMAT_R8G8B8A8_SRGB
constexpr int64_t kCopyFormatBgraSrgb = 50;  // VK_FORMAT_B8G8R8A8_SRGB

// Whether the copy supports this destination format at all.
bool copy_format_supported(int64_t dst_format);

// Whether the staging fill must swizzle R<->B: false for
// R8G8B8A8_SRGB (bytes transfer as-is), true for B8G8R8A8_SRGB.
// False for an unsupported format too — check
// copy_format_supported() first.
bool copy_needs_swizzle(int64_t dst_format);

// Per-pixel R<->B swizzle: dst[i*4+0] = src[i*4+2], dst[i*4+1] =
// src[i*4+1], dst[i*4+2] = src[i*4+0], dst[i*4+3] = src[i*4+3].
// Pure (no Vulkan), so the host test covers it. dst and src must
// not overlap.
void swizzle_rgba_to_bgra(uint8_t* dst, const uint8_t* src,
                          size_t pixel_count);

// Pure validation of one copy request against a swapchain view's
// facts: the extent must equal the view's recommended size, the
// destination format must equal the view's format and be
// supported, and the pixels must be non-null. Returns kCopied
// ("valid") on success, kError with a reason otherwise — never a
// Vulkan call, so the host test covers it with fabricated views.
CopyResult validate_copy_request(const SwapchainView& view, uint32_t width,
                                 uint32_t height, int64_t dst_format,
                                 const uint8_t* pixels);

// Copies one eye's RGBA8 pixels (width * height * 4 bytes, the
// Filament target's read-back order) into one acquired swapchain
// image. With LINKPOINT_QUEST_HAVE_OPENXR this runs the real copy
// on the session's Vulkan device; without the SDK it returns the
// honest shipped-stub answer: kLoaderMissing, no code. Requires an
// attached session and a created swapchain set; the image must be
// acquired first (the driver acquires before it renders — this
// function does not acquire, it only writes the image). The copy
// leaves the image in VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL —
// the layout the OpenXR spec requires at release. Never throws.
CopyResult copy_rgba_to_swapchain_image(uint32_t view_index,
                                        uint32_t image_index,
                                        const uint8_t* pixels,
                                        uint32_t width, uint32_t height,
                                        int64_t dst_format);

// Frees the cached copy state (command pool + staging buffer +
// command buffer + fence). Safe to call when nothing was ever
// created — that is a no-op, not an error. Called by the session
// cleanup before vkDestroyDevice; also safe to call after the
// session is gone (the handles are dead then, so they are only
// zeroed, never destroyed against a dead device).
void destroy_xr_copy();

}  // namespace lpquest
