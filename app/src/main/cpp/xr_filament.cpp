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
// Part 2 adds the Engine step to this translation unit: it DOES
// create one Engine, on the platform, from the JNI copy's
// Builder (the single-copy rule — docs/M2-ZEROCOPY-PART2.md), and
// one SwapChain per XR swapchain. It still never creates a driver,
// a Vulkan instance/device, or an XrSwapchain — it only borrows
// the session's handles (VulkanSharedContext) and the swapchain
// module's images. The stub build (no OpenXR SDK, no Filament
// headers, or no Filament JNI link) answers kLoaderMissing for
// create and success for destroy, and never touches Vulkan or
// OpenXR.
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
// Engine.h MUST be included here, at global scope — never inside
// the lpquest namespace below. Filament's headers refer to
// `backend::` / `utils::` unqualified, which resolves against the
// enclosing namespace; included inside lpquest the lookup finds
// lpquest::(anonymous)::filament and every `using X = backend::X`
// in Engine.h fails (NDK compile, Dec 4, 2026).
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT) && defined(LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
#include <filament/Engine.h>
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
        // Record the index for the frame loop: xrEndFrame needs it,
        // and the platform is the only side that learns it (the
        // acquire happens inside the Engine's beginFrame). It stays
        // recorded across the release — the loop reads it after the
        // eye renders — and is overwritten by the next acquire.
        last_acquired_[view] = static_cast<int32_t>(acquired.image_index);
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

    // The image index the platform last acquired per view (see
    // acquire()): -1 until the first acquire, never cleared on
    // release, so the frame loop can read it after the eye
    // renders. kMaxViews bounds the table like view_index_for().
    int32_t last_acquired(uint32_t view) const {
        if (view >= kMaxViews) return -1;
        return last_acquired_[view];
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
    int32_t last_acquired_[kMaxViews] = {-1, -1, -1, -1, -1, -1, -1, -1};
};

std::unique_ptr<XrVulkanPlatform> g_platform;
filament::backend::VulkanPlatform::VulkanSharedContext g_shared_context;
bool g_have_context = false;

// The Engine built on the platform (part 2): one at a time, owned
// by this module until the Java Engine object takes it — the
// native destroy below is the only way back, and it only destroys
// this tracked Engine, never a foreign pointer.
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT) && defined(LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
filament::Engine* g_engine = nullptr;
#endif  // LINKPOINT_QUEST_HAVE_OPENXR && LINKPOINT_QUEST_HAVE_FILAMENT && LINKPOINT_QUEST_HAVE_FILAMENT_JNI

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
        // destroying it frees the C++ object only. A live Engine
        // outliving its platform is a use-after-free — refuse
        // while one exists (the Engine step destroys its Engine
        // first); the caller learns the order instead of crashing.
#if defined(LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
        if (g_engine != nullptr) {
            FilamentPlatformCallResult out;
            out.ok = false;
            out.reason =
                    "Filament Engine still exists — destroy it before the platform";
            return out;
        }
#endif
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

namespace {

FilamentEngineResult engine_error_result(const std::string& reason) {
    FilamentEngineResult out;
    out.kind = FilamentEngineKind::kError;
    out.reason = reason;
    return out;
}

FilamentEngineResult engine_absent_result(const std::string& reason) {
    FilamentEngineResult out;
    out.kind = FilamentEngineKind::kAbsent;
    out.reason = reason;
    return out;
}

FilamentEngineSwapchainResult engine_swapchain_error_result(
        const std::string& reason) {
    FilamentEngineSwapchainResult out;
    out.kind = FilamentEngineKind::kError;
    out.reason = reason;
    return out;
}

}  // namespace

FilamentEngineResult xr_filament_engine_create() {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT) && defined(LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
    try {
        if (g_engine != nullptr) {
            return engine_error_result("Filament Engine already created");
        }
        if (g_platform == nullptr || !g_have_context) {
            return engine_absent_result(
                    "No Filament platform created — create it first");
        }
        // The single-copy rule (xr_filament.h): Builder::build
        // resolves to libfilament-jni.so in the Gradle build (the
        // JNI .so is linked first) and to the static libs on host
        // — either way the Engine is built by the same Filament
        // code the Java renderer runs against, so its
        // EntityManager is the one the Java side uses.
        filament::Engine* engine = filament::Engine::create(
                filament::Engine::Backend::VULKAN,
                g_platform.get(),
                static_cast<void*>(&g_shared_context));
        if (engine == nullptr) {
            return engine_error_result(
                    "Filament Engine::create returned null");
        }
        g_engine = engine;
        FilamentEngineResult out;
        out.kind = FilamentEngineKind::kReady;
        out.engine = reinterpret_cast<uint64_t>(engine);
        return out;
    } catch (const std::exception& e) {
        g_engine = nullptr;
        return engine_error_result(std::string("Filament Engine create failed: ") +
                                   e.what());
    } catch (...) {
        g_engine = nullptr;
        return engine_error_result("Filament Engine create failed");
    }
#else
    FilamentEngineResult out;
    out.kind = FilamentEngineKind::kLoaderMissing;
    out.reason =
            "Built without the Filament JNI link (or the OpenXR SDK "
            "or Filament headers) — no Engine on the XR platform";
    return out;
#endif
}

FilamentPlatformCallResult xr_filament_engine_destroy(uint64_t engine) {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT) && defined(LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
    try {
        if (engine == 0 || g_engine == nullptr ||
            reinterpret_cast<uint64_t>(g_engine) != engine) {
            FilamentPlatformCallResult out;
            out.ok = false;
            out.reason = "No such Filament Engine to destroy";
            return out;
        }
        // Engine::destroy(Engine*) is exported from
        // libfilament-jni.so (verified by nm, 1.81.0) — the same
        // copy that built the Engine destroys it. The Java Engine
        // object wrapping this pointer must not be destroyed
        // separately: the renderer destroys through the Java
        // object, and this entry point is only for the build
        // failure path (an Engine created but never wrapped).
        filament::Engine::destroy(g_engine);
        g_engine = nullptr;
        FilamentPlatformCallResult out;
        out.ok = true;
        return out;
    } catch (...) {
        FilamentPlatformCallResult out;
        out.ok = false;
        out.reason = "Filament Engine destroy failed";
        return out;
    }
#else
    FilamentPlatformCallResult out;
    out.ok = true;
    return out;
#endif
}

FilamentEngineSwapchainResult xr_filament_engine_swapchain_create(
        uint64_t engine, uint64_t xr_swapchain) {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT) && defined(LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
    try {
        if (engine == 0 || g_engine == nullptr ||
            reinterpret_cast<uint64_t>(g_engine) != engine) {
            return engine_swapchain_error_result(
                    "No such Filament Engine to create a SwapChain on");
        }
        if (xr_swapchain == 0) {
            return engine_swapchain_error_result(
                    "No XR swapchain handle to create a SwapChain for");
        }
        // A virtual call on the JNI-copy Engine: it asks our
        // platform's createSwapChain, which maps the handle to
        // its view and builds the bundle from the runtime's
        // images. Flags 0: the platform ignores them.
        filament::SwapChain* swapchain = g_engine->createSwapChain(
                reinterpret_cast<void*>(xr_swapchain), 0);
        if (swapchain == nullptr) {
            return engine_swapchain_error_result(
                    "Filament Engine::createSwapChain returned null");
        }
        FilamentEngineSwapchainResult out;
        out.kind = FilamentEngineKind::kReady;
        out.swapchain = reinterpret_cast<uint64_t>(swapchain);
        return out;
    } catch (const std::exception& e) {
        return engine_swapchain_error_result(
                std::string("Filament SwapChain create failed: ") + e.what());
    } catch (...) {
        return engine_swapchain_error_result(
                "Filament SwapChain create failed");
    }
#else
    FilamentEngineSwapchainResult out;
    out.kind = FilamentEngineKind::kLoaderMissing;
    out.reason =
            "Built without the Filament JNI link (or the OpenXR SDK "
            "or Filament headers) — no SwapChain on the XR platform";
    return out;
#endif
}

int32_t xr_filament_acquired_index(uint32_t view_index) {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
    if (g_platform == nullptr) return -1;
    return g_platform->last_acquired(view_index);
#else
    (void)view_index;
    return -1;
#endif
}

}  // namespace lpquest
