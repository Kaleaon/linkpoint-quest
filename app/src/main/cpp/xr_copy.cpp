// xr_copy.cpp — see xr_copy.h. Two builds:
//
//  * LINKPOINT_QUEST_HAVE_OPENXR: real copy against the OpenXR
//    loader (SDK 1.1.65, the pin in docs/SEAM.md) on the session's
//    Vulkan device — staging buffer upload + layout transitions +
//    vkCmdCopyBufferToImage, R<->B swizzle when the runtime picked
//    B8G8R8A8_SRGB. Written against the OpenXR 1.x spec and
//    UNVERIFIED-ON-DEVICE until it runs on a Quest.
//  * otherwise: the honest no-runtime stub — copy answers
//    kLoaderMissing, destroy is a no-op. The pure helpers (format
//    decision, swizzle, request validation) live outside the build
//    switch, so the host test covers them in both builds.
#include "xr_copy.h"

#include "xr_session.h"

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// XR_USE_GRAPHICS_API_VULKAN must be defined before
// openxr_platform.h (the session header's Vulkan types live
// behind that guard in the real build). The Vulkan header comes
// first so the Vk* types are declared.
#define XR_USE_GRAPHICS_API_VULKAN
#include <vulkan/vulkan.h>
#include <openxr/openxr.h>
#include <openxr/openxr_platform.h>

#include <cstring>
#endif

namespace lpquest {

namespace {

// The format constants are pinned to the Vulkan header in the real
// build (and to the spec values in the stub build, where the header
// is absent).
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
static_assert(VK_FORMAT_R8G8B8A8_SRGB == 43,
              "kCopyFormatRgbaSrgb must be VK_FORMAT_R8G8B8A8_SRGB");
static_assert(VK_FORMAT_B8G8R8A8_SRGB == 50,
              "kCopyFormatBgraSrgb must be VK_FORMAT_B8G8R8A8_SRGB");
#endif

CopyResult error_result(const std::string& reason) {
    CopyResult out;
    out.kind = CopyKind::kError;
    out.reason = reason;
    return out;
}

CopyResult vk_error_result(const std::string& reason, int32_t vk_result) {
    CopyResult out = error_result(reason);
    out.has_vk_result = true;
    out.vk_result = vk_result;
    return out;
}

}  // namespace

bool copy_format_supported(int64_t dst_format) {
    return dst_format == kCopyFormatRgbaSrgb ||
           dst_format == kCopyFormatBgraSrgb;
}

bool copy_needs_swizzle(int64_t dst_format) {
    return dst_format == kCopyFormatBgraSrgb;
}

void swizzle_rgba_to_bgra(uint8_t* dst, const uint8_t* src,
                          size_t pixel_count) {
    for (size_t i = 0; i < pixel_count; ++i) {
        const size_t o = i * 4;
        dst[o + 0] = src[o + 2];
        dst[o + 1] = src[o + 1];
        dst[o + 2] = src[o + 0];
        dst[o + 3] = src[o + 3];
    }
}

CopyResult validate_copy_request(const SwapchainView& view, uint32_t width,
                                 uint32_t height, int64_t dst_format,
                                 const uint8_t* pixels) {
    if (pixels == nullptr) {
        return error_result("Copy pixels are null — readPixels delivered nothing");
    }
    if (width == 0 || height == 0) {
        return error_result("Copy extent must be non-empty");
    }
    if (width != view.width || height != view.height) {
        return error_result(
            "Copy extent " + std::to_string(width) + "x" +
            std::to_string(height) + " does not match the swapchain view " +
            std::to_string(view.width) + "x" + std::to_string(view.height));
    }
    if (dst_format != view.format) {
        return error_result(
            "Copy destination format " + std::to_string(dst_format) +
            " does not match the swapchain view format " +
            std::to_string(view.format));
    }
    if (!copy_format_supported(dst_format)) {
        return error_result(
            "Copy destination format " + std::to_string(dst_format) +
            " is not supported — only R8G8B8A8_SRGB (43) and "
            "B8G8R8A8_SRGB (50)");
    }
    CopyResult out;
    out.kind = CopyKind::kCopied;
    return out;
}

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// The one copy state, on the session's Vulkan device. All handles
// start null; cleanup destroys in reverse creation order, guarded
// per handle. The staging buffer is recreated when the extent
// changes; the pool + command buffer + fence are created once and
// reused (the command buffer is re-recorded every copy).
struct CopyState {
    VkCommandPool pool = VK_NULL_HANDLE;
    VkCommandBuffer cmd = VK_NULL_HANDLE;
    VkBuffer staging = VK_NULL_HANDLE;
    VkDeviceMemory staging_memory = VK_NULL_HANDLE;
    VkFence fence = VK_NULL_HANDLE;
    uint32_t staging_width = 0;
    uint32_t staging_height = 0;
    bool ready = false;
};

CopyState g_copy;

// The bounded fence wait (1 s): a stuck copy must not stall the
// frame loop forever — the swapchain wait uses the same bound.
constexpr uint64_t kCopyFenceTimeoutNs = 1000000000ULL;

// Finds a memory type with the requested properties, or
// UINT32_MAX when none fits.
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
// fence are created once, on first use.
CopyResult ensure_copy_state(const XrVulkanHandles& vk, uint32_t width,
                             uint32_t height) {
    if (g_copy.ready && g_copy.staging_width == width &&
        g_copy.staging_height == height) {
        CopyResult out;
        out.kind = CopyKind::kCopied;
        return out;
    }
    if (g_copy.staging != VK_NULL_HANDLE) {
        vkDestroyBuffer(vk.device, g_copy.staging, nullptr);
        g_copy.staging = VK_NULL_HANDLE;
    }
    if (g_copy.staging_memory != VK_NULL_HANDLE) {
        vkFreeMemory(vk.device, g_copy.staging_memory, nullptr);
        g_copy.staging_memory = VK_NULL_HANDLE;
    }
    if (!g_copy.ready) {
        VkCommandPoolCreateInfo pool_info{};
        pool_info.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
        pool_info.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
        pool_info.queueFamilyIndex = vk.queue_family_index;
        VkResult rc = vkCreateCommandPool(vk.device, &pool_info, nullptr,
                                          &g_copy.pool);
        if (rc != VK_SUCCESS) {
            return vk_error_result("vkCreateCommandPool failed for the copy",
                                   static_cast<int32_t>(rc));
        }
        VkCommandBufferAllocateInfo alloc_info{};
        alloc_info.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
        alloc_info.commandPool = g_copy.pool;
        alloc_info.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
        alloc_info.commandBufferCount = 1;
        rc = vkAllocateCommandBuffers(vk.device, &alloc_info, &g_copy.cmd);
        if (rc != VK_SUCCESS) {
            return vk_error_result(
                "vkAllocateCommandBuffers failed for the copy",
                static_cast<int32_t>(rc));
        }
        VkFenceCreateInfo fence_info{};
        fence_info.sType = VK_STRUCTURE_TYPE_FENCE_CREATE_INFO;
        rc = vkCreateFence(vk.device, &fence_info, nullptr, &g_copy.fence);
        if (rc != VK_SUCCESS) {
            return vk_error_result("vkCreateFence failed for the copy",
                                   static_cast<int32_t>(rc));
        }
        g_copy.ready = true;
    }
    const VkDeviceSize size =
        static_cast<VkDeviceSize>(width) * height * 4;
    VkBufferCreateInfo buffer_info{};
    buffer_info.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    buffer_info.size = size;
    buffer_info.usage = VK_BUFFER_USAGE_TRANSFER_SRC_BIT;
    buffer_info.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    VkResult rc = vkCreateBuffer(vk.device, &buffer_info, nullptr,
                                 &g_copy.staging);
    if (rc != VK_SUCCESS) {
        return vk_error_result("vkCreateBuffer failed for the copy staging",
                               static_cast<int32_t>(rc));
    }
    VkMemoryRequirements mem_req{};
    vkGetBufferMemoryRequirements(vk.device, g_copy.staging, &mem_req);
    const uint32_t mem_type = find_memory_type(
        vk.physical_device, mem_req.memoryTypeBits,
        VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT |
            VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
    if (mem_type == UINT32_MAX) {
        return error_result(
            "No host-visible coherent memory type for the copy staging "
            "buffer");
    }
    VkMemoryAllocateInfo alloc_info{};
    alloc_info.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    alloc_info.allocationSize = mem_req.size;
    alloc_info.memoryTypeIndex = mem_type;
    rc = vkAllocateMemory(vk.device, &alloc_info, nullptr,
                          &g_copy.staging_memory);
    if (rc != VK_SUCCESS) {
        return vk_error_result(
            "vkAllocateMemory failed for the copy staging",
            static_cast<int32_t>(rc));
    }
    rc = vkBindBufferMemory(vk.device, g_copy.staging, g_copy.staging_memory,
                            0);
    if (rc != VK_SUCCESS) {
        return vk_error_result(
            "vkBindBufferMemory failed for the copy staging",
            static_cast<int32_t>(rc));
    }
    g_copy.staging_width = width;
    g_copy.staging_height = height;
    CopyResult out;
    out.kind = CopyKind::kCopied;
    return out;
}

// Records one image-memory barrier on the command buffer.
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

}  // namespace

CopyResult copy_rgba_to_swapchain_image(uint32_t view_index,
                                        uint32_t image_index,
                                        const uint8_t* pixels,
                                        uint32_t width, uint32_t height,
                                        int64_t dst_format) {
    if (!xr_session_attached()) {
        CopyResult out;
        out.kind = CopyKind::kAbsent;
        out.reason = "No OpenXR session attached — attach first";
        return out;
    }
    if (!xr_swapchains_created()) {
        CopyResult out;
        out.kind = CopyKind::kAbsent;
        out.reason = "No swapchains created — create first";
        return out;
    }
    const SwapchainViewFacts view_facts = xr_swapchain_view(view_index);
    if (!view_facts.ok) {
        return error_result(view_facts.reason);
    }
    const CopyResult valid = validate_copy_request(
        view_facts.view, width, height, dst_format, pixels);
    if (valid.kind != CopyKind::kCopied) {
        return valid;
    }
    const SwapchainImageHandle handle =
        xr_swapchain_image_handle(view_index, image_index);
    if (!handle.ok) {
        return error_result(handle.reason);
    }
    const XrVulkanHandles vk = xr_session_vulkan_handles();
    if (vk.device == VK_NULL_HANDLE || vk.queue == VK_NULL_HANDLE) {
        return error_result(
            "OpenXR session has no Vulkan device / queue to copy on");
    }
    const CopyResult ready = ensure_copy_state(vk, width, height);
    if (ready.kind != CopyKind::kCopied) {
        return ready;
    }
    const VkImage dst_image =
        reinterpret_cast<VkImage>(handle.handle);

    // 1. Fill the staging buffer (swizzling when the runtime picked
    // BGRA). HOST_COHERENT, so no flush is needed after the write.
    const VkDeviceSize size =
        static_cast<VkDeviceSize>(width) * height * 4;
    void* mapped = nullptr;
    VkResult rc = vkMapMemory(vk.device, g_copy.staging_memory, 0, size, 0,
                              &mapped);
    if (rc != VK_SUCCESS) {
        return vk_error_result("vkMapMemory failed for the copy staging",
                               static_cast<int32_t>(rc));
    }
    if (copy_needs_swizzle(dst_format)) {
        swizzle_rgba_to_bgra(static_cast<uint8_t*>(mapped), pixels,
                             static_cast<size_t>(width) * height);
    } else {
        std::memcpy(mapped, pixels, static_cast<size_t>(size));
    }
    vkUnmapMemory(vk.device, g_copy.staging_memory);

    // 2. Record: UNDEFINED -> TRANSFER_DST_OPTIMAL, the buffer->image
    // copy, then TRANSFER_DST_OPTIMAL -> COLOR_ATTACHMENT_OPTIMAL.
    // The acquired image starts UNDEFINED (the runtime hands it over
    // with no layout promise — the app must transition before use),
    // and the OpenXR spec requires COLOR_ATTACHMENT_OPTIMAL at
    // release, so the copy ends there, not in TRANSFER_DST_OPTIMAL.
    VkCommandBufferBeginInfo begin_info{};
    begin_info.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    begin_info.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    rc = vkBeginCommandBuffer(g_copy.cmd, &begin_info);
    if (rc != VK_SUCCESS) {
        return vk_error_result("vkBeginCommandBuffer failed for the copy",
                               static_cast<int32_t>(rc));
    }
    record_barrier(g_copy.cmd, dst_image, 0, VK_ACCESS_TRANSFER_WRITE_BIT,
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
    vkCmdCopyBufferToImage(g_copy.cmd, g_copy.staging, dst_image,
                           VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 1, &region);
    record_barrier(g_copy.cmd, dst_image, VK_ACCESS_TRANSFER_WRITE_BIT,
                   VK_ACCESS_COLOR_ATTACHMENT_READ_BIT |
                       VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT,
                   VK_PIPELINE_STAGE_TRANSFER_BIT,
                   VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT,
                   VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                   VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
    rc = vkEndCommandBuffer(g_copy.cmd);
    if (rc != VK_SUCCESS) {
        vkResetCommandPool(vk.device, g_copy.pool, 0);
        return vk_error_result("vkEndCommandBuffer failed for the copy",
                               static_cast<int32_t>(rc));
    }

    // 3. Submit and wait (bounded): the copy must be done before the
    // image is released back to the runtime.
    VkSubmitInfo submit_info{};
    submit_info.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submit_info.commandBufferCount = 1;
    submit_info.pCommandBuffers = &g_copy.cmd;
    rc = vkQueueSubmit(vk.queue, 1, &submit_info, g_copy.fence);
    if (rc != VK_SUCCESS) {
        vkResetCommandPool(vk.device, g_copy.pool, 0);
        return vk_error_result("vkQueueSubmit failed for the copy",
                               static_cast<int32_t>(rc));
    }
    rc = vkWaitForFences(vk.device, 1, &g_copy.fence, VK_TRUE,
                         kCopyFenceTimeoutNs);
    vkResetFences(vk.device, 1, &g_copy.fence);
    vkResetCommandPool(vk.device, g_copy.pool, 0);
    if (rc != VK_SUCCESS) {
        return vk_error_result(
            rc == VK_TIMEOUT
                ? "Copy fence wait timed out — the copy may not have landed"
                : "vkWaitForFences failed for the copy",
            static_cast<int32_t>(rc));
    }
    CopyResult out;
    out.kind = CopyKind::kCopied;
    return out;
}

void destroy_xr_copy() {
    const XrVulkanHandles vk = xr_session_vulkan_handles();
    if (vk.device != VK_NULL_HANDLE) {
        // No copy is in flight here: every copy fence-waits before
        // it returns, and this runs from the session cleanup after
        // the session ended. Wait idle anyway, so a torn-down
        // command buffer is never destroyed under live work.
        vkDeviceWaitIdle(vk.device);
        if (g_copy.fence != VK_NULL_HANDLE) {
            vkDestroyFence(vk.device, g_copy.fence, nullptr);
        }
        if (g_copy.staging != VK_NULL_HANDLE) {
            vkDestroyBuffer(vk.device, g_copy.staging, nullptr);
        }
        if (g_copy.staging_memory != VK_NULL_HANDLE) {
            vkFreeMemory(vk.device, g_copy.staging_memory, nullptr);
        }
        if (g_copy.pool != VK_NULL_HANDLE) {
            // Destroying the pool frees the command buffer with it.
            vkDestroyCommandPool(vk.device, g_copy.pool, nullptr);
        }
    }
    g_copy = CopyState{};
}

#else  // no OpenXR SDK at build time

CopyResult copy_rgba_to_swapchain_image(uint32_t /* view_index */,
                                        uint32_t /* image_index */,
                                        const uint8_t* /* pixels */,
                                        uint32_t /* width */,
                                        uint32_t /* height */,
                                        int64_t /* dst_format */) {
    CopyResult out;
    out.kind = CopyKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no copy on this build";
    out.has_vk_result = false;
    return out;
}

void destroy_xr_copy() {}  // stub: nothing was ever created

#endif

}  // namespace lpquest
