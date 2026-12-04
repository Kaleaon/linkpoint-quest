// xr_filament.cpp — Filament on the XR session's Vulkan device (zero-copy, part 1).
//
// The platform object the follow-up Engine step hands to
// Engine::create(Backend::VULKAN, platform, sharedContext), plus
// the swapchain mapping Filament's backend calls through:
//
//   createSwapChain(nativeWindow) — nativeWindow IS the
//     XrSwapchain handle (the Engine step passes
//     xr_swapchain_handle(view)); the platform maps it back to
//     its view and builds the bundle from the swapchain module's
//     enumerated images. One Filament SwapChain per XR view:
//     view 0 LEFT, view 1 RIGHT, matching the PRIMARY_STEREO
//     order the swapchain step creates.
//   acquire() — acquire_xr_swapchain_image + wait (1 s bounded,
//     the swapchain module's discipline); a failed wait releases
//     the image so the next acquire is not wedged, exactly like
//     SwapchainEyeImagesAdapter. The image is already waited on,
//     so imageReadySemaphore stays null — the backend waits on
//     nothing.
//   present() — an empty vkQueueSubmit waiting on
//     finishedDrawing (the backend's "drawing is done" signal),
//     then release_xr_swapchain_image. Releasing before the GPU
//     finished drawing into the image would be a use-after-release
//     hazard, and a binary semaphore cannot be waited on from the
//     host — the empty submit is the legal queue-side wait.
//   getSwapChainBundle() — the stored bundle: the runtime's
//     images, its format (already a VkFormat value), its extent,
//     layerCount 1, depth null (Filament manages depth itself;
//     the runtime provides color images only).
//
// Layout note: getCustomization() clears
// transitionSwapChainImageLayoutForPresent. XR images are released
// to the runtime, never presented through WSI — Filament must NOT
// transition them to PRESENT_SRC_KHR. The render pass leaves them
// in COLOR_ATTACHMENT_OPTIMAL, which is the layout the native
// copy path already proved the runtime accepts at release
// (docs/M2-COPY.md). Whether the backend honours the flag for an
// external bundle is UNVERIFIED-ON-DEVICE, like everything else
// here.
//
// This translation unit never creates an Engine, a driver, a
// Vulkan instance/device, or an XrSwapchain — it only borrows the
// session's handles (VulkanSharedContext) and the swapchain
// module's images. The stub build (no OpenXR SDK or no Filament
// headers) answers kLoaderMissing for create and success for
// destroy, and never touches Vulkan or OpenXR.
#include "xr_filament.h"

#include <cstddef>
#include <map>
#include <memory>
#include <utility>
#include <vector>

#include "xr_session.h"
#include "xr_swapchain.h"

#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
#include <backend/platforms/VulkanPlatform.h>
#endif

namespace lpquest {
namespace {

FilamentPlatformResult error_result(const std::string& reason) {
    FilamentPlatformResult out;
    out.kind = FilamentPlatformKind::kError;
    out.reason = reason;
    return out;
}

FilamentPlatformResult absent_result(const std::string& reason) {
    FilamentPlatformResult out;
    out.kind = FilamentPlatformKind::kAbsent;
    out.reason = reason;
    return out;
}

#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)

// The platform, bound to one XR session's Vulkan context. One
// platform at a time (module state below); the Engine step must
// destroy its Engine before this platform is destroyed.
class XrVulkanPlatform : public filament::backend::VulkanPlatform {
public:
    explicit XrVulkanPlatform(
            filament::backend::VulkanPlatform::VulkanSharedContext shared_context)
        : shared_context_(shared_context) {}

    // XR images are released, not presented: see the layout note
    // in the file header. Everything else keeps the default.
    filament::backend::VulkanPlatform::Customization getCustomization()
            const noexcept override {
        filament::backend::VulkanPlatform::Customization customization;
        customization.transitionSwapChainImageLayoutForPresent = false;
        return customization;
    }

    // No WSI surface: XR owns the images, no vkCreateSwapchainKHR.
    filament::backend::VulkanPlatform::ExtensionSet
    getSwapchainInstanceExtensions() const override {
        return {};
    }

    // Never called: XR has no VkSurfaceKHR (createSwapChain is
    // overridden below and never asks for one). The pure virtual
    // still needs a body, so it answers the honest null surface.
    filament::backend::VulkanPlatform::SurfaceBundle createVkSurfaceKHR(
            void*, VkInstance, uint64_t) const noexcept override {
        return filament::backend::VulkanPlatform::SurfaceBundle{
            VK_NULL_HANDLE, VkExtent2D{0, 0}};
    }

    SwapChainPtr createSwapChain(void* nativeWindow, uint64_t /*flags*/,
                                 VkExtent2D /*extent*/) override {
        if (nativeWindow == nullptr) return nullptr;
        const XrSwapchain swapchain =
                reinterpret_cast<XrSwapchain>(nativeWindow);
        const uint32_t view = view_index_for(swapchain);
        if (view == kNoView) return nullptr;
        const SwapchainViewFacts facts = xr_swapchain_view(view);
        if (!facts.ok || facts.view.image_count == 0) return nullptr;
        auto record = std::make_unique<XrSwapChainRecord>();
        record->view_index = view;
        record->bundle.colors = utils::FixedCapacityVector<VkImage>(
                facts.view.image_count);
        record->bundle.colorFormat =
                static_cast<VkFormat>(facts.view.format);
        record->bundle.depth = VK_NULL_HANDLE;
        record->bundle.depthFormat = VK_FORMAT_UNDEFINED;
        record->bundle.extent = VkExtent2D{facts.view.width, facts.view.height};
        record->bundle.layerCount = 1;
        record->bundle.isProtected = false;
        for (uint32_t i = 0; i < facts.view.image_count; ++i) {
            const SwapchainImageHandle image =
                    xr_swapchain_image_handle(view, i);
            if (!image.ok || image.handle == 0) return nullptr;
            record->bundle.colors[i] =
                    reinterpret_cast<VkImage>(image.handle);
        }
        SwapChainPtr handle =
                reinterpret_cast<SwapChainPtr>(record.get());
        records_.emplace(handle, std::move(record));
        return handle;
    }

    SwapChainBundle getSwapChainBundle(SwapChainPtr handle) override {
        const auto it = records_.find(handle);
        if (it == records_.end()) return {};
        return it->second->bundle;
    }

    VkResult acquire(SwapChainPtr handle, ImageSyncData* out) override {
        if (out == nullptr) return VK_ERROR_UNKNOWN;
        const auto it = records_.find(handle);
        if (it == records_.end()) return VK_ERROR_UNKNOWN;
        const uint32_t view = it->second->view_index;
        const SwapchainCallResult acquired = acquire_xr_swapchain_image(view);
        if (acquired.kind != SwapchainKind::kCreated) {
            return VK_ERROR_UNKNOWN;
        }
        const SwapchainCallResult waited = wait_xr_swapchain_image(view);
        if (waited.kind != SwapchainKind::kCreated) {
            // A failed wait keeps the image acquired (swapchain
            // module contract) — release it here so the next
            // acquire is not wedged.
            release_xr_swapchain_image(view);
            return VK_ERROR_UNKNOWN;
        }
        out->imageIndex = static_cast<uint32_t>(acquired.image_index);
        // Already waited: the image is ready, no semaphore to wait on.
        out->imageReadySemaphore = VK_NULL_HANDLE;
        return VK_SUCCESS;
    }

    VkResult present(SwapChainPtr handle, uint32_t /*index*/,
                     VkSemaphore finished_drawing) override {
        const auto it = records_.find(handle);
        if (it == records_.end()) return VK_ERROR_UNKNOWN;
        const uint32_t view = it->second->view_index;
        if (finished_drawing != VK_NULL_HANDLE) {
            // The backend signals finishedDrawing when the frame's
            // GPU work is done; wait for it on the session's queue
            // before releasing the image (an empty submit is the
            // legal queue-side wait for a binary semaphore). A
            // failed submit still releases — a wedged swapchain is
            // worse than a possibly-early release — but the real
            // VkResult is returned, never a made-up one.
            const XrVulkanHandles vk = xr_session_vulkan_handles();
            if (vk.queue == VK_NULL_HANDLE) return VK_ERROR_UNKNOWN;
            VkPipelineStageFlags stage = VK_PIPELINE_STAGE_ALL_COMMANDS_BIT;
            VkSubmitInfo submit{};
            submit.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
            submit.waitSemaphoreCount = 1;
            submit.pWaitSemaphores = &finished_drawing;
            submit.pWaitDstStageMask = &stage;
            const VkResult submitted =
                    vkQueueSubmit(vk.queue, 1, &submit, VK_NULL_HANDLE);
            if (submitted != VK_SUCCESS) {
                release_xr_swapchain_image(view);
                return submitted;
            }
        }
        const SwapchainCallResult released =
                release_xr_swapchain_image(view);
        if (released.kind != SwapchainKind::kCreated) {
            return VK_ERROR_UNKNOWN;
        }
        return VK_SUCCESS;
    }

    bool hasResized(SwapChainPtr /*handle*/) override {
        // The runtime's recommended size never changes for a
        // created swapchain set; recreate() below is the no-op.
        return false;
    }

    bool isProtected(SwapChainPtr /*handle*/) override { return false; }

    VkResult recreate(SwapChainPtr handle) override {
        // XR swapchains are not resized: the bundle is unchanged.
        if (records_.find(handle) == records_.end()) {
            return VK_ERROR_UNKNOWN;
        }
        return VK_SUCCESS;
    }

    void destroy(SwapChainPtr handle) override {
        // Free our record only — the XrSwapchain stays owned by
        // the swapchain module, which destroys it with the set.
        records_.erase(handle);
    }

private:
    struct XrSwapChainRecord {
        uint32_t view_index = 0;
        filament::backend::VulkanPlatform::SwapChainBundle bundle;
    };

    // PRIMARY_STEREO is two views; the cap keeps a bad handle from
    // looping forever through view facts that never end.
    static constexpr uint32_t kMaxViews = 8;
    static constexpr uint32_t kNoView = 0xFFFFFFFF;

    // Which view a swapchain handle belongs to, by comparing
    // against the swapchain module's handles. kNoView when the
    // handle is not one of this set's swapchains.
    static uint32_t view_index_for(XrSwapchain swapchain) {
        for (uint32_t view = 0; view < kMaxViews; ++view) {
            const XrSwapchainHandle known = xr_swapchain_handle(view);
            if (!known.ok) return kNoView;
            if (known.handle == swapchain) return view;
        }
        return kNoView;
    }

    filament::backend::VulkanPlatform::VulkanSharedContext shared_context_;
    std::map<SwapChainPtr, std::unique_ptr<XrSwapChainRecord>> records_;
};

std::unique_ptr<XrVulkanPlatform> g_platform;
filament::backend::VulkanPlatform::VulkanSharedContext g_shared_context;
bool g_have_context = false;

#endif  // LINKPOINT_QUEST_HAVE_OPENXR && LINKPOINT_QUEST_HAVE_FILAMENT

}  // namespace

FilamentPlatformResult xr_filament_platform_create() {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
    try {
        if (g_platform != nullptr) {
            return error_result("Filament platform already created");
        }
        if (!xr_session_attached()) {
            return absent_result(
                    "No XR session attached — attach first");
        }
        const XrVulkanHandles vk = xr_session_vulkan_handles();
        if (vk.device == VK_NULL_HANDLE) {
            return error_result(
                    "Attached session has no Vulkan device");
        }
        // The shared context hands Filament the session's Vulkan
        // objects: the same instance / device / queue the
        // swapchain images belong to, which is the whole point
        // (two devices never share a VkImage). Queue index 0: the
        // session module's binding used index 0 (xr_session.cpp).
        filament::backend::VulkanPlatform::VulkanSharedContext context;
        context.instance = vk.instance;
        context.physicalDevice = vk.physical_device;
        context.logicalDevice = vk.device;
        context.graphicsQueueFamilyIndex = vk.queue_family_index;
        context.graphicsQueueIndex = 0;
        context.debugUtilsEnabled = false;
        context.debugMarkersSupported = false;
        context.multiviewSupported = false;
        g_platform = std::make_unique<XrVulkanPlatform>(context);
        g_shared_context = context;
        g_have_context = true;
        FilamentPlatformResult out;
        out.kind = FilamentPlatformKind::kReady;
        return out;
    } catch (const std::exception& e) {
        g_platform.reset();
        g_have_context = false;
        return error_result(std::string("Filament platform create failed: ") +
                            e.what());
    } catch (...) {
        g_platform.reset();
        g_have_context = false;
        return error_result("Filament platform create failed");
    }
#else
    FilamentPlatformResult out;
    out.kind = FilamentPlatformKind::kLoaderMissing;
    out.reason =
            "Built without the OpenXR SDK or Filament headers "
            "(no Vulkan platform)";
    return out;
#endif
}

FilamentPlatformCallResult xr_filament_platform_destroy() {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
    try {
        // The platform owns no Vulkan objects and no swapchains:
        // destroying it frees the C++ object only. The Engine step
        // must have destroyed its Engine first — a live Engine
        // outliving its platform is a use-after-free.
        g_platform.reset();
        g_have_context = false;
        FilamentPlatformCallResult out;
        out.ok = true;
        return out;
    } catch (...) {
        FilamentPlatformCallResult out;
        out.ok = false;
        out.reason = "Filament platform destroy failed";
        return out;
    }
#else
    FilamentPlatformCallResult out;
    out.ok = true;
    return out;
#endif
}

bool xr_filament_platform_created() {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
    return g_platform != nullptr;
#else
    return false;
#endif
}

#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
filament::backend::VulkanPlatform* xr_filament_platform() {
    return g_platform.get();
}

const filament::backend::VulkanPlatform::VulkanSharedContext*
xr_filament_shared_context() {
    return g_have_context ? &g_shared_context : nullptr;
}
#endif

}  // namespace lpquest
