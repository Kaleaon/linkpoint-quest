// xr_quad.cpp — see xr_quad.h. Two builds:
//
//  * LINKPOINT_QUEST_HAVE_OPENXR: the real quad swapchain against
//    the OpenXR loader (SDK 1.1.65, the pin in docs/SEAM.md), with
//    the placeholder pixels uploaded through the copy step's
//    staging pattern (xr_copy.cpp). Written against the OpenXR 1.x
//    spec and UNVERIFIED-ON-DEVICE until it runs on a Quest.
//  * otherwise: the honest no-runtime stub — create answers
//    kLoaderMissing, acquire answers kError, destroy succeeds
//    (nothing was ever created).
//
// The pixel generator (quad_panel_pixels) and the format check are
// pure — they need no runtime, no device, and no session, so the
// host test covers them fully in both builds. The Vulkan upload
// path itself (staging buffer + barriers + vkCmdCopyBufferToImage)
// needs a live session + quad swapchain, so it is a
// first-run-on-hardware item (UNVERIFIED-ON-DEVICE).
//
// The quad swapchain borrows the session from xr_session.cpp (via
// xr_session_handles()); the session module owns the session
// lifetime, and its cleanup destroys the quad swapchain first, so
// a live swapchain can never outlive its session.
#include "xr_quad.h"

#include <cstring>
#include <vector>

#include "xr_copy.h"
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
#endif

namespace lpquest {

bool quad_format_supported(int64_t dst_format) {
    return dst_format == kCopyFormatRgbaSrgb ||
        dst_format == kCopyFormatBgraSrgb;
}

namespace {

// --- Placeholder pixels (pure, both builds). ---

// The panel palette: a dark slate gradient, a teal accent border,
// near-white title text, teal subtitle text.
struct Rgba {
    uint8_t r;
    uint8_t g;
    uint8_t b;
    uint8_t a;
};

constexpr Rgba kGradientTop{26, 34, 51, 255};
constexpr Rgba kGradientBottom{13, 17, 23, 255};
constexpr Rgba kBorder{45, 212, 191, 255};
constexpr Rgba kTitleText{235, 240, 245, 255};
constexpr Rgba kSubtitleText{45, 212, 191, 255};
constexpr Rgba kRule{24, 90, 84, 255};

// A 5x7 bitmap font, row-major: 7 rows per glyph, each row's low
// 5 bits are the row's pixels, bit 4 the leftmost column. Index 0
// is the space (all clear); 1-26 are 'A'-'Z'; 27-36 are '0'-'9';
// 37-68 are the ASCII punctuation in order:
// ! " # $ % & ' ( ) * + , - . / : ; < = > ? @ [ \ ] ^ _ ` { | } ~
// (M4 step 6 — the VR keyboard's symbol page needs them, and the
// letters page's ".", "-", "_", "@" keys need labels at all).
// Anything else maps to the space — the panel never draws a glyph
// it does not have.
constexpr uint8_t kFont[69][7] = {
    {0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00},  // space
    {0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11},  // A
    {0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E},  // B
    {0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E},  // C
    {0x1E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x1E},  // D
    {0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F},  // E
    {0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10},  // F
    {0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F},  // G
    {0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11},  // H
    {0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E},  // I
    {0x07, 0x02, 0x02, 0x02, 0x02, 0x12, 0x0C},  // J
    {0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11},  // K
    {0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F},  // L
    {0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11},  // M
    {0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11},  // N
    {0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E},  // O
    {0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10},  // P
    {0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D},  // Q
    {0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11},  // R
    {0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E},  // S
    {0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04},  // T
    {0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E},  // U
    {0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04},  // V
    {0x11, 0x11, 0x11, 0x15, 0x15, 0x1B, 0x11},  // W
    {0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11},  // X
    {0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04},  // Y
    {0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F},  // Z
    {0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E},  // 0
    {0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E},  // 1
    {0x0E, 0x11, 0x01, 0x06, 0x08, 0x10, 0x1F},  // 2
    {0x1F, 0x02, 0x04, 0x02, 0x01, 0x11, 0x0E},  // 3
    {0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02},  // 4
    {0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E},  // 5
    {0x06, 0x08, 0x10, 0x1E, 0x11, 0x11, 0x0E},  // 6
    {0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08},  // 7
    {0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E},  // 8
    {0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C},  // 9
    {0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x04},  // !
    {0x0A, 0x0A, 0x0A, 0x00, 0x00, 0x00, 0x00},  // "
    {0x0A, 0x0A, 0x1F, 0x0A, 0x1F, 0x0A, 0x0A},  // #
    {0x04, 0x0F, 0x14, 0x0E, 0x05, 0x1E, 0x04},  // $
    {0x18, 0x19, 0x02, 0x04, 0x08, 0x13, 0x03},  // %
    {0x0C, 0x12, 0x14, 0x08, 0x15, 0x12, 0x0D},  // &
    {0x04, 0x04, 0x08, 0x00, 0x00, 0x00, 0x00},  // '
    {0x02, 0x04, 0x08, 0x08, 0x08, 0x04, 0x02},  // (
    {0x08, 0x04, 0x02, 0x02, 0x02, 0x04, 0x08},  // )
    {0x00, 0x04, 0x15, 0x0E, 0x15, 0x04, 0x00},  // *
    {0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00},  // +
    {0x00, 0x00, 0x00, 0x00, 0x0C, 0x04, 0x08},  // ,
    {0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00},  // -
    {0x00, 0x00, 0x00, 0x00, 0x00, 0x0C, 0x0C},  // .
    {0x01, 0x02, 0x02, 0x04, 0x08, 0x08, 0x10},  // /
    {0x00, 0x0C, 0x0C, 0x00, 0x0C, 0x0C, 0x00},  // :
    {0x00, 0x0C, 0x0C, 0x00, 0x0C, 0x04, 0x08},  // ;
    {0x02, 0x04, 0x08, 0x10, 0x08, 0x04, 0x02},  // <
    {0x00, 0x00, 0x1F, 0x00, 0x1F, 0x00, 0x00},  // =
    {0x08, 0x04, 0x02, 0x01, 0x02, 0x04, 0x08},  // >
    {0x0E, 0x11, 0x01, 0x02, 0x04, 0x00, 0x04},  // ?
    {0x0E, 0x11, 0x17, 0x15, 0x16, 0x10, 0x0E},  // @
    {0x0E, 0x08, 0x08, 0x08, 0x08, 0x08, 0x0E},  // [
    {0x10, 0x08, 0x08, 0x04, 0x02, 0x02, 0x01},  // backslash
    {0x0E, 0x02, 0x02, 0x02, 0x02, 0x02, 0x0E},  // ]
    {0x04, 0x0A, 0x11, 0x00, 0x00, 0x00, 0x00},  // ^
    {0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1F},  // _
    {0x08, 0x04, 0x02, 0x00, 0x00, 0x00, 0x00},  // `
    {0x02, 0x04, 0x04, 0x0E, 0x04, 0x04, 0x02},  // {
    {0x04, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04},  // |
    {0x08, 0x04, 0x04, 0x0E, 0x04, 0x04, 0x08},  // }
    {0x00, 0x00, 0x0E, 0x15, 0x08, 0x00, 0x00},  // ~
};

constexpr char kPunctuation[] = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";

const uint8_t* glyph_rows(char c) {
    if (c >= 'A' && c <= 'Z') return kFont[1 + (c - 'A')];
    if (c >= '0' && c <= '9') return kFont[27 + (c - '0')];
    for (int i = 0; kPunctuation[i] != '\0'; ++i) {
        if (kPunctuation[i] == c) return kFont[37 + i];
    }
    return kFont[0];
}

void put_pixel(uint8_t* dst, uint32_t width, uint32_t x, uint32_t y,
               Rgba color) {
    const size_t offset = (static_cast<size_t>(y) * width + x) * 4;
    dst[offset + 0] = color.r;
    dst[offset + 1] = color.g;
    dst[offset + 2] = color.b;
    dst[offset + 3] = color.a;
}

// Draws one text line in the font at the given scale (each glyph
// pixel becomes scale x scale output pixels), left-aligned at
// (x0, y0). Characters outside the font render as spaces. Pixels
// outside the image are skipped, never written out of bounds.
void draw_text(uint8_t* dst, uint32_t width, uint32_t height,
               const char* text, uint32_t scale, uint32_t x0, uint32_t y0,
               Rgba color) {
    const uint32_t advance = 5 * scale + scale;  // glyph + one-pixel gap
    for (uint32_t i = 0; text[i] != '\0'; ++i) {
        const uint8_t* rows = glyph_rows(text[i]);
        for (uint32_t row = 0; row < 7; ++row) {
            for (uint32_t col = 0; col < 5; ++col) {
                if ((rows[row] & (0x10u >> col)) == 0) continue;
                for (uint32_t dy = 0; dy < scale; ++dy) {
                    for (uint32_t dx = 0; dx < scale; ++dx) {
                        const uint32_t x =
                            x0 + i * advance + col * scale + dx;
                        const uint32_t y = y0 + row * scale + dy;
                        if (x < width && y < height) {
                            put_pixel(dst, width, x, y, color);
                        }
                    }
                }
            }
        }
    }
}

}  // namespace

void quad_panel_pixels(uint32_t width, uint32_t height, uint8_t* dst) {
    // Vertical gradient, top row first.
    for (uint32_t y = 0; y < height; ++y) {
        const uint32_t t = height > 1 ? (y * 256) / (height - 1) : 0;
        const uint8_t r = static_cast<uint8_t>(
            kGradientTop.r +
            (static_cast<int>(kGradientBottom.r) - kGradientTop.r) *
                static_cast<int>(t) / 256);
        const uint8_t g = static_cast<uint8_t>(
            kGradientTop.g +
            (static_cast<int>(kGradientBottom.g) - kGradientTop.g) *
                static_cast<int>(t) / 256);
        const uint8_t b = static_cast<uint8_t>(
            kGradientTop.b +
            (static_cast<int>(kGradientBottom.b) - kGradientTop.b) *
                static_cast<int>(t) / 256);
        for (uint32_t x = 0; x < width; ++x) {
            put_pixel(dst, width, x, y, Rgba{r, g, b, 255});
        }
    }
    // Accent border, 4 px on every edge.
    for (uint32_t y = 0; y < height; ++y) {
        for (uint32_t x = 0; x < width; ++x) {
            if (x < 4 || y < 4 || x >= width - 4 || y >= height - 4) {
                put_pixel(dst, width, x, y, kBorder);
            }
        }
    }
    // "LINKPOINT" over "LOGIN", centred — only when the panel is
    // big enough to hold them (the default 1024x512 is; a smaller
    // panel still gets the gradient + border). A smaller panel
    // must never draw text it cannot fit.
    if (width >= 340 && height >= 300) {
        const uint32_t title_scale = 6;
        const uint32_t title_advance = 5 * title_scale + title_scale;
        const uint32_t title_width = 9 * title_advance - title_scale;
        const uint32_t title_x = (width - title_width) / 2;
        const uint32_t title_y = height / 4;
        draw_text(dst, width, height, "LINKPOINT", title_scale, title_x,
                  title_y, kTitleText);
        const uint32_t rule_y = title_y + 7 * title_scale + 16;
        for (uint32_t x = title_x; x < title_x + title_width; ++x) {
            put_pixel(dst, width, x, rule_y, kRule);
            put_pixel(dst, width, x, rule_y + 1, kRule);
        }
        const uint32_t sub_scale = 4;
        const uint32_t sub_advance = 5 * sub_scale + sub_scale;
        const uint32_t sub_width = 5 * sub_advance - sub_scale;
        const uint32_t sub_x = (width - sub_width) / 2;
        const uint32_t sub_y = rule_y + 24;
        draw_text(dst, width, height, "LOGIN", sub_scale, sub_x, sub_y,
                  kSubtitleText);
    }
}

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// The one created quad swapchain + its fill state, on the
// session's Vulkan device. All handles start null; cleanup
// destroys in reverse creation order, guarded per handle. The
// staging buffer is recreated when the extent changes; the pool +
// command buffer + fence are created once and reused (the command
// buffer is re-recorded every fill).
struct QuadState {
    XrSwapchain swapchain = XR_NULL_HANDLE;
    std::vector<XrSwapchainImageVulkanKHR> images;
    int32_t acquired = -1;
    QuadView view;
    VkCommandPool pool = VK_NULL_HANDLE;
    VkCommandBuffer cmd = VK_NULL_HANDLE;
    VkBuffer staging = VK_NULL_HANDLE;
    VkDeviceMemory staging_memory = VK_NULL_HANDLE;
    VkFence fence = VK_NULL_HANDLE;
    uint32_t staging_width = 0;
    uint32_t staging_height = 0;
    bool fill_ready = false;
};

QuadState g_quad;

// The bounded fence wait (1 s): a stuck fill must not stall the
// frame loop forever — the swapchain wait uses the same bound.
constexpr uint64_t kQuadFenceTimeoutNs = 1000000000ULL;

// The bounded swapchain image wait (1 s) — the swapchain
// module's acquire / wait uses the same bound.
constexpr int64_t kQuadWaitTimeoutNs = 1000000000LL;

// Destroys the fill state (staging buffer + command pool + fence)
// when the session's Vulkan device is still alive; when the
// session is already gone the handles are dead, so they are only
// zeroed, never destroyed against a dead device (the copy
// module's rule — destroy_xr_copy() does the same).
void destroy_quad_fill_state(const XrVulkanHandles& vk) {
    if (vk.device != VK_NULL_HANDLE) {
        if (g_quad.staging != VK_NULL_HANDLE) {
            vkDestroyBuffer(vk.device, g_quad.staging, nullptr);
        }
        if (g_quad.staging_memory != VK_NULL_HANDLE) {
            vkFreeMemory(vk.device, g_quad.staging_memory, nullptr);
        }
        if (g_quad.fence != VK_NULL_HANDLE) {
            vkDestroyFence(vk.device, g_quad.fence, nullptr);
        }
        if (g_quad.pool != VK_NULL_HANDLE) {
            // Destroying the pool frees the command buffer too.
            vkDestroyCommandPool(vk.device, g_quad.pool, nullptr);
        }
    }
    g_quad.pool = VK_NULL_HANDLE;
    g_quad.cmd = VK_NULL_HANDLE;
    g_quad.staging = VK_NULL_HANDLE;
    g_quad.staging_memory = VK_NULL_HANDLE;
    g_quad.fence = VK_NULL_HANDLE;
    g_quad.staging_width = 0;
    g_quad.staging_height = 0;
    g_quad.fill_ready = false;
}

// Destroys the quad swapchain and resets the state. Safe to call
// on a half-built state (a failed create) and on an empty one.
void cleanup_quad() {
    const XrVulkanHandles vk = xr_session_vulkan_handles();
    destroy_quad_fill_state(vk);
    if (g_quad.swapchain != XR_NULL_HANDLE) {
        xrDestroySwapchain(g_quad.swapchain);
        g_quad.swapchain = XR_NULL_HANDLE;
    }
    g_quad.images.clear();
    g_quad.acquired = -1;
    g_quad.view = QuadView{};
}

QuadResult error_result(const std::string& reason) {
    QuadResult out;
    out.kind = QuadKind::kError;
    out.reason = reason;
    return out;
}

QuadResult xr_error_result(const std::string& reason, XrResult rc) {
    QuadResult out = error_result(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

QuadCallResult call_error(const std::string& reason) {
    QuadCallResult out;
    out.kind = QuadKind::kError;
    out.reason = reason;
    return out;
}

QuadCallResult call_xr_error(const std::string& reason, XrResult rc) {
    QuadCallResult out = call_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

QuadCallResult call_vk_error(const std::string& reason, VkResult rc) {
    QuadCallResult out = call_error(reason);
    out.has_vk_result = true;
    out.vk_result = static_cast<int32_t>(rc);
    return out;
}

// A runtime that died between attach and create answers with a
// runtime code; that is Absent, not a generic Error — the same
// mapping the attach uses.
QuadResult runtime_result(const std::string& reason, XrResult rc) {
    QuadResult out;
    out.kind = (rc == XR_ERROR_RUNTIME_UNAVAILABLE ||
                rc == XR_ERROR_RUNTIME_FAILURE)
                   ? QuadKind::kAbsent
                   : QuadKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

// The runtime's format list, best first: sRGB 8-bit RGBA, then
// sRGB 8-bit BGRA, then whatever the runtime offered first. The
// format is always one the runtime enumerated — never invented.
// The caller then checks quad_format_supported(): a first offer
// outside the two sRGB formats is a create-time error, because the
// fill only knows how to write those two.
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

// Finds a memory type with the requested properties, or
// UINT32_MAX when none fits (the copy module's helper, same
// shape — the two modules do not share state).
uint32_t find_memory_type(VkPhysicalDevice physical, uint32_t type_bits,
                          VkMemoryPropertyFlags properties) {
    VkPhysicalDeviceMemoryProperties mem_props{};
    vkGetPhysicalDeviceMemoryProperties(physical, &mem_props);
    for (uint32_t i = 0; i < mem_props.memoryTypeCount; ++i) {
        if ((type_bits & (1u << i)) != 0 &&
            (mem_props.memoryTypes[i].propertyFlags & properties) ==
                properties) {
            return i;
        }
    }
    return UINT32_MAX;
}

// Creates the staging buffer for this extent (destroying the old
// one first when the extent changed). The pool + command buffer +
// fence are created once, on first use (the copy module's shape).
QuadCallResult ensure_quad_fill_state(const XrVulkanHandles& vk,
                                      uint32_t width, uint32_t height) {
    if (g_quad.fill_ready && g_quad.staging_width == width &&
        g_quad.staging_height == height) {
        QuadCallResult out;
        out.kind = QuadKind::kCreated;
        return out;
    }
    if (g_quad.staging != VK_NULL_HANDLE) {
        vkDestroyBuffer(vk.device, g_quad.staging, nullptr);
        g_quad.staging = VK_NULL_HANDLE;
    }
    if (g_quad.staging_memory != VK_NULL_HANDLE) {
        vkFreeMemory(vk.device, g_quad.staging_memory, nullptr);
        g_quad.staging_memory = VK_NULL_HANDLE;
    }
    if (!g_quad.fill_ready) {
        VkCommandPoolCreateInfo pool_info{};
        pool_info.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
        pool_info.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
        pool_info.queueFamilyIndex = vk.queue_family_index;
        VkResult rc = vkCreateCommandPool(vk.device, &pool_info, nullptr,
                                          &g_quad.pool);
        if (rc != VK_SUCCESS) {
            return call_vk_error(
                "vkCreateCommandPool failed for the quad fill",
                rc);
        }
        VkCommandBufferAllocateInfo alloc_info{};
        alloc_info.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
        alloc_info.commandPool = g_quad.pool;
        alloc_info.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
        alloc_info.commandBufferCount = 1;
        rc = vkAllocateCommandBuffers(vk.device, &alloc_info, &g_quad.cmd);
        if (rc != VK_SUCCESS) {
            return call_vk_error(
                "vkAllocateCommandBuffers failed for the quad fill", rc);
        }
        VkFenceCreateInfo fence_info{};
        fence_info.sType = VK_STRUCTURE_TYPE_FENCE_CREATE_INFO;
        rc = vkCreateFence(vk.device, &fence_info, nullptr, &g_quad.fence);
        if (rc != VK_SUCCESS) {
            return call_vk_error("vkCreateFence failed for the quad fill",
                                 rc);
        }
        g_quad.fill_ready = true;
    }
    const VkDeviceSize size =
        static_cast<VkDeviceSize>(width) * height * 4;
    VkBufferCreateInfo buffer_info{};
    buffer_info.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    buffer_info.size = size;
    buffer_info.usage = VK_BUFFER_USAGE_TRANSFER_SRC_BIT;
    buffer_info.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    VkResult rc = vkCreateBuffer(vk.device, &buffer_info, nullptr,
                                 &g_quad.staging);
    if (rc != VK_SUCCESS) {
        return call_vk_error(
            "vkCreateBuffer failed for the quad fill staging", rc);
    }
    VkMemoryRequirements mem_req{};
    vkGetBufferMemoryRequirements(vk.device, g_quad.staging, &mem_req);
    const uint32_t mem_type = find_memory_type(
        vk.physical_device, mem_req.memoryTypeBits,
        VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT |
            VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
    if (mem_type == UINT32_MAX) {
        return call_error(
            "No host-visible coherent memory type for the quad fill "
            "staging buffer");
    }
    VkMemoryAllocateInfo alloc_info{};
    alloc_info.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    alloc_info.allocationSize = mem_req.size;
    alloc_info.memoryTypeIndex = mem_type;
    rc = vkAllocateMemory(vk.device, &alloc_info, nullptr,
                          &g_quad.staging_memory);
    if (rc != VK_SUCCESS) {
        return call_vk_error(
            "vkAllocateMemory failed for the quad fill staging", rc);
    }
    rc = vkBindBufferMemory(vk.device, g_quad.staging,
                            g_quad.staging_memory, 0);
    if (rc != VK_SUCCESS) {
        return call_vk_error(
            "vkBindBufferMemory failed for the quad fill staging", rc);
    }
    g_quad.staging_width = width;
    g_quad.staging_height = height;
    QuadCallResult out;
    out.kind = QuadKind::kCreated;
    return out;
}

// Records one image-memory barrier on the command buffer (the
// copy module's helper, same shape).
void record_barrier(VkCommandBuffer cmd, VkImage image,
                    VkAccessFlags src_access, VkAccessFlags dst_access,
                    VkPipelineStageFlags src_stage,
                    VkPipelineStageFlags dst_stage, VkImageLayout old_layout,
                    VkImageLayout new_layout) {
    VkImageMemoryBarrier barrier{};
    barrier.sType = VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;
    barrier.srcAccessMask = src_access;
    barrier.dstAccessMask = dst_access;
    barrier.oldLayout = old_layout;
    barrier.newLayout = new_layout;
    barrier.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    barrier.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    barrier.image = image;
    barrier.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
    barrier.subresourceRange.baseMipLevel = 0;
    barrier.subresourceRange.levelCount = 1;
    barrier.subresourceRange.baseArrayLayer = 0;
    barrier.subresourceRange.layerCount = 1;
    vkCmdPipelineBarrier(cmd, src_stage, dst_stage, 0, 0, nullptr, 0,
                         nullptr, 1, &barrier);
}

// Uploads pixels into one acquired quad image: the caller's
// pixels when supplied (M4 step 4 — the live login form's),
// else the placeholder pixels generated in software. Either way
// the bytes go through the staging buffer (swizzling when the
// runtime picked BGRA), then record UNDEFINED ->
// TRANSFER_DST_OPTIMAL, the buffer->image copy, then
// TRANSFER_DST_OPTIMAL -> COLOR_ATTACHMENT_OPTIMAL — the layout
// the OpenXR spec requires at release. Submits and fence-waits
// (bounded 1 s): the fill must be done before the image is
// released back to the runtime.
QuadCallResult upload_quad_pixels(const XrVulkanHandles& vk,
                                  VkImage dst_image, uint32_t width,
                                  uint32_t height, int64_t dst_format,
                                  const uint8_t* caller_pixels,
                                  size_t caller_size) {
    const QuadCallResult ready =
        ensure_quad_fill_state(vk, width, height);
    if (ready.kind != QuadKind::kCreated) {
        return ready;
    }
    // A caller buffer must be exactly one frame — a short buffer
    // would upload a torn image, a long one would read past the
    // staging buffer. The acquire entry checks this too; the
    // upload checks again, because it is the last line of defence.
    if (caller_pixels != nullptr &&
        caller_size != static_cast<size_t>(width) * height * 4) {
        return call_error(
            "Panel pixel buffer size does not match the quad "
            "swapchain image");
    }
    const VkDeviceSize size =
        static_cast<VkDeviceSize>(width) * height * 4;
    void* mapped = nullptr;
    VkResult rc = vkMapMemory(vk.device, g_quad.staging_memory, 0, size, 0,
                              &mapped);
    if (rc != VK_SUCCESS) {
        return call_vk_error(
            "vkMapMemory failed for the quad fill staging", rc);
    }
    if (dst_format == kCopyFormatBgraSrgb) {
        if (caller_pixels != nullptr) {
            swizzle_rgba_to_bgra(static_cast<uint8_t*>(mapped),
                                 caller_pixels,
                                 static_cast<size_t>(width) * height);
        } else {
            std::vector<uint8_t> pixels(static_cast<size_t>(size));
            quad_panel_pixels(width, height, pixels.data());
            swizzle_rgba_to_bgra(static_cast<uint8_t*>(mapped),
                                 pixels.data(),
                                 static_cast<size_t>(width) * height);
        }
    } else if (caller_pixels != nullptr) {
        std::memcpy(mapped, caller_pixels, static_cast<size_t>(size));
    } else {
        std::vector<uint8_t> pixels(static_cast<size_t>(size));
        quad_panel_pixels(width, height, pixels.data());
        std::memcpy(mapped, pixels.data(), static_cast<size_t>(size));
    }
    vkUnmapMemory(vk.device, g_quad.staging_memory);

    VkCommandBufferBeginInfo begin_info{};
    begin_info.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    begin_info.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    rc = vkBeginCommandBuffer(g_quad.cmd, &begin_info);
    if (rc != VK_SUCCESS) {
        return call_vk_error(
            "vkBeginCommandBuffer failed for the quad fill", rc);
    }
    record_barrier(g_quad.cmd, dst_image, 0, VK_ACCESS_TRANSFER_WRITE_BIT,
                   VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,
                   VK_PIPELINE_STAGE_TRANSFER_BIT,
                   VK_IMAGE_LAYOUT_UNDEFINED,
                   VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);
    VkBufferImageCopy region{};
    region.bufferOffset = 0;
    region.bufferRowLength = 0;    // tightly packed
    region.bufferImageHeight = 0;  // tightly packed
    region.imageSubresource.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
    region.imageSubresource.mipLevel = 0;
    region.imageSubresource.baseArrayLayer = 0;
    region.imageSubresource.layerCount = 1;
    region.imageOffset = {0, 0, 0};
    region.imageExtent = {width, height, 1};
    vkCmdCopyBufferToImage(g_quad.cmd, g_quad.staging, dst_image,
                           VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 1, &region);
    record_barrier(g_quad.cmd, dst_image, VK_ACCESS_TRANSFER_WRITE_BIT,
                   VK_ACCESS_COLOR_ATTACHMENT_READ_BIT |
                       VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT,
                   VK_PIPELINE_STAGE_TRANSFER_BIT,
                   VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT,
                   VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                   VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
    rc = vkEndCommandBuffer(g_quad.cmd);
    if (rc != VK_SUCCESS) {
        vkResetCommandPool(vk.device, g_quad.pool, 0);
        return call_vk_error("vkEndCommandBuffer failed for the quad fill",
                             rc);
    }
    VkSubmitInfo submit_info{};
    submit_info.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submit_info.commandBufferCount = 1;
    submit_info.pCommandBuffers = &g_quad.cmd;
    rc = vkQueueSubmit(vk.queue, 1, &submit_info, g_quad.fence);
    if (rc != VK_SUCCESS) {
        vkResetCommandPool(vk.device, g_quad.pool, 0);
        return call_vk_error("vkQueueSubmit failed for the quad fill", rc);
    }
    rc = vkWaitForFences(vk.device, 1, &g_quad.fence, VK_TRUE,
                         kQuadFenceTimeoutNs);
    vkResetFences(vk.device, 1, &g_quad.fence);
    vkResetCommandPool(vk.device, g_quad.pool, 0);
    if (rc != VK_SUCCESS) {
        return call_vk_error(
            rc == VK_TIMEOUT
                ? "Quad fill fence wait timed out — the fill may not have landed"
                : "vkWaitForFences failed for the quad fill",
            rc);
    }
    QuadCallResult out;
    out.kind = QuadKind::kCreated;
    return out;
}

// Releases the acquired quad image back to the runtime, when one
// is out. The release result is the caller's to report — a failed
// release after a failed wait still leaves the image acquired, so
// the caller must not retry the acquire blindly.
QuadCallResult release_acquired() {
    if (g_quad.acquired < 0) {
        QuadCallResult out;
        out.kind = QuadKind::kCreated;
        return out;
    }
    XrSwapchainImageReleaseInfo release_info{
        XR_TYPE_SWAPCHAIN_IMAGE_RELEASE_INFO};
    const XrResult rc = xrReleaseSwapchainImage(g_quad.swapchain,
                                                &release_info);
    g_quad.acquired = -1;
    if (XR_FAILED(rc)) {
        return call_xr_error("xrReleaseSwapchainImage failed for the quad",
                             rc);
    }
    QuadCallResult out;
    out.kind = QuadKind::kCreated;
    return out;
}

}  // namespace

QuadResult create_xr_quad_swapchain(uint32_t width, uint32_t height) {
    if (g_quad.swapchain != XR_NULL_HANDLE) {
        return error_result("Quad swapchain is already created");
    }
    if (width == 0 || height == 0) {
        return error_result("Quad swapchain size must be positive");
    }
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return error_result("No OpenXR session attached — attach first");
    }

    // 1. The runtime's swapchain formats; pick from its list.
    uint32_t format_count = 0;
    XrResult rc = xrEnumerateSwapchainFormats(handles.session, 0,
                                              &format_count, nullptr);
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
    if (!quad_format_supported(format)) {
        return error_result(
            "Runtime offers no supported quad format — only R8G8B8A8_SRGB "
            "(43) and B8G8R8A8_SRGB (50) can be filled");
    }

    // 2. The quad swapchain, at the panel's pixel size. Colour
    // attachment (the runtime composites it) + transfer dst (the
    // fill uploads into it) — the projection swapchains are colour
    // attachment only, because nothing uploads into them.
    XrSwapchainCreateInfo create_info{XR_TYPE_SWAPCHAIN_CREATE_INFO};
    create_info.usageFlags = XR_SWAPCHAIN_USAGE_COLOR_ATTACHMENT_BIT |
        XR_SWAPCHAIN_USAGE_TRANSFER_DST_BIT;
    create_info.format = format;
    create_info.sampleCount = 1;
    create_info.width = width;
    create_info.height = height;
    create_info.faceCount = 1;
    create_info.arraySize = 1;
    create_info.mipCount = 1;
    XrSwapchain swapchain = XR_NULL_HANDLE;
    rc = xrCreateSwapchain(handles.session, &create_info, &swapchain);
    if (XR_FAILED(rc)) {
        QuadResult out =
            xr_error_result("xrCreateSwapchain failed for the quad", rc);
        cleanup_quad();
        return out;
    }
    g_quad.swapchain = swapchain;

    // 3. The swapchain's images (Vulkan handles the fill uploads
    // into). The count is reported; the handles stay native.
    uint32_t image_count = 0;
    rc = xrEnumerateSwapchainImages(swapchain, 0, &image_count, nullptr);
    if (XR_FAILED(rc) || image_count == 0) {
        QuadResult out = XR_SUCCEEDED(rc)
            ? error_result(
                  "xrEnumerateSwapchainImages returned no quad images")
            : xr_error_result(
                  "xrEnumerateSwapchainImages failed for the quad", rc);
        cleanup_quad();
        return out;
    }
    std::vector<XrSwapchainImageVulkanKHR> images(
        image_count, {XR_TYPE_SWAPCHAIN_IMAGE_VULKAN_KHR});
    rc = xrEnumerateSwapchainImages(
        swapchain, image_count, &image_count,
        reinterpret_cast<XrSwapchainImageBaseHeader*>(images.data()));
    if (XR_FAILED(rc)) {
        QuadResult out = xr_error_result(
            "xrEnumerateSwapchainImages failed for the quad", rc);
        cleanup_quad();
        return out;
    }
    g_quad.images = std::move(images);
    g_quad.view.width = width;
    g_quad.view.height = height;
    g_quad.view.format = format;
    g_quad.view.image_count = image_count;

    QuadResult out;
    out.kind = QuadKind::kCreated;
    out.view = g_quad.view;
    return out;
}

QuadCallResult acquire_fill_release_quad_image_with_pixels(
    const uint8_t* pixels, size_t size) {
    if (g_quad.swapchain == XR_NULL_HANDLE) {
        return call_error("No quad swapchain created — create first");
    }
    if (pixels != nullptr &&
        size != static_cast<size_t>(g_quad.view.width) *
                      g_quad.view.height * 4) {
        return call_error(
            "Panel pixel buffer size does not match the quad "
            "swapchain image");
    }
    if (g_quad.acquired >= 0) {
        return call_error(
            "Quad image already acquired — release first");
    }
    XrSwapchainImageAcquireInfo acquire_info{
        XR_TYPE_SWAPCHAIN_IMAGE_ACQUIRE_INFO};
    uint32_t image_index = 0;
    XrResult rc = xrAcquireSwapchainImage(g_quad.swapchain, &acquire_info,
                                          &image_index);
    if (XR_FAILED(rc)) {
        return call_xr_error(
            "xrAcquireSwapchainImage failed for the quad", rc);
    }
    g_quad.acquired = static_cast<int32_t>(image_index);

    XrSwapchainImageWaitInfo wait_info{XR_TYPE_SWAPCHAIN_IMAGE_WAIT_INFO};
    wait_info.timeout = kQuadWaitTimeoutNs;
    rc = xrWaitSwapchainImage(g_quad.swapchain, &wait_info);
    if (XR_FAILED(rc)) {
        const QuadCallResult wait_failed = call_xr_error(
            "xrWaitSwapchainImage failed for the quad", rc);
        // A timeout keeps the image acquired — release it anyway,
        // so the next acquire is not wedged.
        release_acquired();
        return wait_failed;
    }

    const XrVulkanHandles vk = xr_session_vulkan_handles();
    if (vk.device == VK_NULL_HANDLE || vk.queue == VK_NULL_HANDLE) {
        release_acquired();
        return call_error(
            "OpenXR session has no Vulkan device / queue to fill on");
    }
    if (image_index >= g_quad.images.size()) {
        release_acquired();
        return call_error("Quad swapchain image index out of range");
    }
    const VkImage dst_image = g_quad.images[image_index].image;
    const QuadCallResult filled = upload_quad_pixels(
        vk, dst_image, g_quad.view.width, g_quad.view.height,
        g_quad.view.format, pixels, size);
    // The image is released either way — a failed fill must not
    // leave it acquired.
    const QuadCallResult released = release_acquired();
    if (filled.kind != QuadKind::kCreated) {
        return filled;
    }
    if (released.kind != QuadKind::kCreated) {
        return released;
    }
    QuadCallResult out;
    out.kind = QuadKind::kCreated;
    out.image_index = static_cast<int32_t>(image_index);
    return out;
}

QuadCallResult acquire_fill_release_quad_image() {
    // A null pixel buffer means the placeholder pixels — the
    // entry above generates them when no caller pixels arrive.
    return acquire_fill_release_quad_image_with_pixels(nullptr, 0);
}

QuadCallResult destroy_xr_quad_swapchain() {
    if (g_quad.swapchain == XR_NULL_HANDLE && !g_quad.fill_ready) {
        QuadCallResult out;
        out.kind = QuadKind::kCreated;
        return out;
    }
    cleanup_quad();
    QuadCallResult out;
    out.kind = QuadKind::kCreated;
    return out;
}

QuadViewFacts xr_quad_view() {
    QuadViewFacts out;
    if (g_quad.swapchain == XR_NULL_HANDLE) {
        out.reason = "No quad swapchain created — create first";
        return out;
    }
    out.ok = true;
    out.view = g_quad.view;
    return out;
}

XrQuadSwapchainHandle xr_quad_swapchain_handle() {
    XrQuadSwapchainHandle out;
    if (g_quad.swapchain == XR_NULL_HANDLE) {
        out.reason = "No quad swapchain created — create first";
        return out;
    }
    out.ok = true;
    out.handle = g_quad.swapchain;
    return out;
}

bool xr_quad_created() { return g_quad.swapchain != XR_NULL_HANDLE; }

#else

QuadResult create_xr_quad_swapchain(uint32_t /* width */,
                                    uint32_t /* height */) {
    QuadResult out;
    out.kind = QuadKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no quad panel on this build";
    out.has_xr_result = false;
    return out;
}

QuadCallResult acquire_fill_release_quad_image() {
    QuadCallResult out;
    out.kind = QuadKind::kError;
    out.reason = "No quad swapchain created — the loader stub never "
                 "creates one";
    return out;
}

QuadCallResult acquire_fill_release_quad_image_with_pixels(
    const uint8_t* /* pixels */, size_t /* size */) {
    QuadCallResult out;
    out.kind = QuadKind::kError;
    out.reason = "No quad swapchain created — the loader stub never "
                 "creates one";
    return out;
}

QuadCallResult destroy_xr_quad_swapchain() {
    QuadCallResult out;
    out.kind = QuadKind::kCreated;
    return out;
}

QuadViewFacts xr_quad_view() {
    QuadViewFacts out;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no quad panel on this build";
    return out;
}

bool xr_quad_created() { return false; }

#endif

}  // namespace lpquest
