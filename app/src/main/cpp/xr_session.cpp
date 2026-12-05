// xr_session.cpp — see xr_session.h. Two builds:
//
//  * LINKPOINT_QUEST_HAVE_OPENXR: real attach against the OpenXR
//    loader (SDK 1.1.65, the pin in docs/SEAM.md). Instance with
//    XR_KHR_vulkan_enable2, Vulkan instance + device through the
//    loader's enable2 helpers (xrGetInstanceProcAddr — extension
//    functions are never loader exports), xrCreateSession with an
//    XrGraphicsBindingVulkanKHR, xrBeginSession on PRIMARY_STEREO.
//    Written against the OpenXR 1.x spec and UNVERIFIED-ON-DEVICE
//    until it runs on a Quest.
//  * otherwise: the honest no-runtime stub — attach answers
//    kLoaderMissing, begin/end answer kError, detach succeeds
//    (nothing to destroy).
//
// The eye-gaze extension is enabled here when the runtime offers
// it (M3 capture seams, docs/M3-CAPTURE.md): this instance
// enables XR_EXT_eye_gaze_interaction, XR_EXT_hand_tracking and
// XR_FB_body_tracking alongside XR_KHR_vulkan_enable2 — only the
// ones the runtime enumerated — and reads each one's
// system-properties support flag at attach time. M5 face tracking
// (docs/M5-FACE-TRACKING.md) rides the same seam with
// XR_FB_face_tracking2, visual support only.
#include "xr_session.h"

#include "xr_copy.h"
#include "xr_frame.h"
#include "xr_quad.h"
#include "xr_sample.h"
#include "xr_face.h"
#include "xr_swapchain.h"

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// XR_USE_GRAPHICS_API_VULKAN must be defined before
// openxr_platform.h: the XR_KHR_vulkan_enable2 types (structs,
// PFNs, extension name) live behind that guard. The Vulkan header
// comes first so the Vk* types are declared.
#define XR_USE_GRAPHICS_API_VULKAN
#include <vulkan/vulkan.h>
#include <openxr/openxr.h>
#include <openxr/openxr_platform.h>

#include <algorithm>
#include <cstring>
#include <vector>
#endif

namespace lpquest {

// The pinned capture-extension order (eye gaze, hand tracking,
// body tracking, face tracking): the order they are enabled on the
// instance and reported on the wire. Pure std:: — no OpenXR dependency, so
// both builds define it and the host test exercises the rule.
std::vector<std::string> select_capture_extensions(
    const std::vector<std::string>& enumerated) {
    static const char* kCaptureExtensions[] = {
        kCaptureEyeGazeExtensionName,
        kCaptureHandTrackingExtensionName,
        kCaptureBodyTrackingExtensionName,
        kCaptureFaceTrackingExtensionName,
    };
    std::vector<std::string> out;
    for (const char* name : kCaptureExtensions) {
        for (const std::string& offered : enumerated) {
            if (offered == name) {
                out.emplace_back(name);
                break;
            }
        }
    }
    return out;
}

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// The one attached session. All handles start null; cleanup
// destroys in reverse creation order, guarded per handle.
struct SessionState {
    XrInstance instance = XR_NULL_HANDLE;
    XrSystemId system_id = XR_NULL_SYSTEM_ID;
    std::string runtime_name;
    std::string system_name;
    VkInstance vk_instance = VK_NULL_HANDLE;
    VkPhysicalDevice vk_physical_device = VK_NULL_HANDLE;
    VkDevice vk_device = VK_NULL_HANDLE;
    uint32_t queue_family_index = 0;
    VkQueue queue = VK_NULL_HANDLE;
    XrSession session = XR_NULL_HANDLE;
    bool begun = false;
    // M3 capture facts (docs/M3-CAPTURE.md): stored at attach so
    // the sampler can read which extensions were enabled.
    XrCaptureFacts capture_facts;
};

SessionState g_state;

// Destroys everything attach() created, in reverse order, and
// resets the state. Safe to call on a half-built state (a failed
// attach) and on an empty one. The face tracker goes first, then
// the capture: their trackers / action spaces / reference space
// must never outlive the session they were created against
// (destroy_xr_face_tracker() / destroy_xr_capture() are no-ops
// when none exists) — then the frame spaces, then the swapchains,
// then the quad swapchain (its fill state lives on the same
// Vulkan device), before the Vulkan device they were created on
// is destroyed (destroy_xr_frame_spaces() /
// destroy_xr_swapchains() / destroy_xr_quad_swapchain() are
// no-ops when none exist; destroy_xr_copy() is a no-op when no
// copy ever ran).
void cleanup_state() {
    destroy_xr_face_tracker();
    destroy_xr_capture();
    destroy_xr_frame_spaces();
    destroy_xr_swapchains();
    destroy_xr_quad_swapchain();
    destroy_xr_copy();
    if (g_state.session != XR_NULL_HANDLE) {
        xrDestroySession(g_state.session);
        g_state.session = XR_NULL_HANDLE;
    }
    if (g_state.vk_device != VK_NULL_HANDLE) {
        vkDestroyDevice(g_state.vk_device, nullptr);
        g_state.vk_device = VK_NULL_HANDLE;
    }
    if (g_state.vk_instance != VK_NULL_HANDLE) {
        vkDestroyInstance(g_state.vk_instance, nullptr);
        g_state.vk_instance = VK_NULL_HANDLE;
    }
    g_state.vk_physical_device = VK_NULL_HANDLE;
    if (g_state.instance != XR_NULL_HANDLE) {
        xrDestroyInstance(g_state.instance);
        g_state.instance = XR_NULL_HANDLE;
    }
    g_state.system_id = XR_NULL_SYSTEM_ID;
    g_state.runtime_name.clear();
    g_state.system_name.clear();
    g_state.queue_family_index = 0;
    g_state.queue = VK_NULL_HANDLE;
    g_state.begun = false;
    g_state.capture_facts = XrCaptureFacts{};
}

AttachResult error_result(const std::string& reason) {
    AttachResult out;
    out.kind = AttachKind::kError;
    out.reason = reason;
    return out;
}

AttachResult xr_error_result(const std::string& reason, XrResult rc) {
    AttachResult out = error_result(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

SessionCallResult call_error(const std::string& reason) {
    SessionCallResult out;
    out.kind = AttachKind::kError;
    out.reason = reason;
    return out;
}

SessionCallResult call_xr_error(const std::string& reason, XrResult rc) {
    SessionCallResult out = call_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

// Fetches an enable2 function through xrGetInstanceProcAddr. The
// loader does not export extension functions directly — a missing
// entry point is a real failure, never a null call.
template <typename T>
bool load_proc(XrInstance instance, const char* name, T* out) {
    PFN_xrVoidFunction fn = nullptr;
    if (XR_FAILED(xrGetInstanceProcAddr(instance, name, &fn)) ||
        fn == nullptr) {
        return false;
    }
    *out = reinterpret_cast<T>(fn);
    return true;
}

// Splits the runtime's space-separated required-extension string
// (xrGetVulkan*ExtensionsKHR) into names.
std::vector<std::string> split_extensions(const std::string& blob) {
    std::vector<std::string> names;
    size_t start = 0;
    while (start < blob.size()) {
        const size_t space = blob.find(' ', start);
        const std::string name =
            blob.substr(start, space == std::string::npos
                                   ? std::string::npos
                                   : space - start);
        if (!name.empty()) names.push_back(name);
        if (space == std::string::npos) break;
        start = space + 1;
    }
    return names;
}

// Queries the runtime's required Vulkan instance extensions and
// appends them to the create info's list (the loader adds them to
// what it creates; the app's own list stays empty — this shell
// needs no surface or validation extensions for the headset).
bool required_instance_extensions(
    PFN_xrGetVulkanInstanceExtensionsKHR get_extensions, XrInstance instance,
    XrSystemId system, std::vector<const char*>* names,
    std::vector<std::string>* owned) {
    uint32_t count = 0;
    XrResult rc = get_extensions(instance, system, 0, &count, nullptr);
    if (XR_FAILED(rc) || count == 0) return XR_SUCCEEDED(rc);
    std::string buffer(count, '\0');
    rc = get_extensions(instance, system, count, &count, buffer.data());
    if (XR_FAILED(rc)) return false;
    buffer.resize(std::strlen(buffer.c_str()));
    for (const std::string& name : split_extensions(buffer)) {
        owned->push_back(name);
        names->push_back(owned->back().c_str());
    }
    return true;
}

bool required_device_extensions(
    PFN_xrGetVulkanDeviceExtensionsKHR get_extensions, XrInstance instance,
    XrSystemId system, std::vector<const char*>* names,
    std::vector<std::string>* owned) {
    uint32_t count = 0;
    XrResult rc = get_extensions(instance, system, 0, &count, nullptr);
    if (XR_FAILED(rc) || count == 0) return XR_SUCCEEDED(rc);
    std::string buffer(count, '\0');
    rc = get_extensions(instance, system, count, &count, buffer.data());
    if (XR_FAILED(rc)) return false;
    buffer.resize(std::strlen(buffer.c_str()));
    for (const std::string& name : split_extensions(buffer)) {
        owned->push_back(name);
        names->push_back(owned->back().c_str());
    }
    return true;
}

}  // namespace

AttachResult attach_xr_session() {
    if (g_state.session != XR_NULL_HANDLE ||
        g_state.instance != XR_NULL_HANDLE) {
        return error_result("OpenXR session is already attached");
    }

    // 1. Instance extensions: enumerate the runtime's list once.
    // XR_KHR_vulkan_enable2 must be there — without it there is no
    // Vulkan graphics binding to attach. The capture extensions
    // are best-effort (M3, docs/M3-CAPTURE.md): only the ones the
    // runtime enumerated are enabled on the instance, and a missing
    // one never fails the attach — the facts report which ones
    // were enabled instead.
    uint32_t count = 0;
    XrResult rc = xrEnumerateInstanceExtensionProperties(
        nullptr, 0, &count, nullptr);
    bool vulkan_enable2 = false;
    std::vector<std::string> enumerated;
    if (XR_SUCCEEDED(rc) && count > 0) {
        std::vector<XrExtensionProperties> props(
            count, {XR_TYPE_EXTENSION_PROPERTIES});
        rc = xrEnumerateInstanceExtensionProperties(
            nullptr, count, &count, props.data());
        if (XR_SUCCEEDED(rc)) {
            for (uint32_t i = 0; i < count; ++i) {
                enumerated.emplace_back(props[i].extensionName);
                if (std::strcmp(props[i].extensionName,
                                XR_KHR_VULKAN_ENABLE2_EXTENSION_NAME) == 0) {
                    vulkan_enable2 = true;
                }
            }
        }
    }
    if (!vulkan_enable2) {
        return error_result(
            "Runtime does not offer XR_KHR_vulkan_enable2 — "
            "no Vulkan session attach possible");
    }
    const std::vector<std::string> capture_extensions =
        select_capture_extensions(enumerated);

    // 2. Instance, with the Vulkan extension plus the capture
    // extensions the runtime offered (M3). The enabled list is
    // built from the enumerated names, so xrCreateInstance can
    // never fail for a capture extension the runtime does not
    // have — it simply is not in the list.
    std::vector<const char*> enabled_extensions;
    enabled_extensions.push_back(XR_KHR_VULKAN_ENABLE2_EXTENSION_NAME);
    for (const std::string& name : capture_extensions) {
        enabled_extensions.push_back(name.c_str());
    }
    XrInstanceCreateInfo create_info{XR_TYPE_INSTANCE_CREATE_INFO};
    std::strncpy(create_info.applicationInfo.applicationName,
                 "Linkpoint Quest", XR_MAX_APPLICATION_NAME_SIZE - 1);
    create_info.applicationInfo.applicationVersion = 1;
    std::strncpy(create_info.applicationInfo.engineName, "linkpoint-base",
                 XR_MAX_ENGINE_NAME_SIZE - 1);
    create_info.applicationInfo.engineVersion = 1;
    create_info.applicationInfo.apiVersion = XR_CURRENT_API_VERSION;
    create_info.enabledExtensionCount =
        static_cast<uint32_t>(enabled_extensions.size());
    create_info.enabledExtensionNames = enabled_extensions.data();
    XrInstance instance = XR_NULL_HANDLE;
    rc = xrCreateInstance(&create_info, &instance);
    if (XR_FAILED(rc)) {
        AttachResult out;
        out.kind = (rc == XR_ERROR_RUNTIME_UNAVAILABLE ||
                    rc == XR_ERROR_RUNTIME_FAILURE)
                       ? AttachKind::kAbsent
                       : AttachKind::kError;
        out.reason = "xrCreateInstance failed";
        out.has_xr_result = true;
        out.xr_result = static_cast<int32_t>(rc);
        return out;
    }
    g_state.instance = instance;

    // 3. The HMD system.
    XrSystemGetInfo get_info{XR_TYPE_SYSTEM_GET_INFO};
    get_info.formFactor = XR_FORM_FACTOR_HEAD_MOUNTED_DISPLAY;
    XrSystemId system_id = XR_NULL_SYSTEM_ID;
    rc = xrGetSystem(instance, &get_info, &system_id);
    if (XR_FAILED(rc)) {
        const AttachResult out = xr_error_result(
            "No head-mounted display system found", rc);
        cleanup_state();
        return out;
    }
    g_state.system_id = system_id;

    // Capture support (M3): which capture extensions this instance
    // enabled, and the runtime's system-properties answer for each
    // one. The property structs are chained onto
    // XrSystemProperties only for extensions that are enabled —
    // the spec says the app must not send structs for extensions
    // it did not enable. The query is best-effort like the names:
    // if it fails, the capture facts stay unreported
    // (capture_known false) and the attach still proceeds — the
    // session is about rendering; capture is best-effort.
    const bool eye_gaze_enabled =
        std::find(capture_extensions.begin(), capture_extensions.end(),
                  std::string(kCaptureEyeGazeExtensionName)) !=
        capture_extensions.end();
    const bool hand_tracking_enabled =
        std::find(capture_extensions.begin(), capture_extensions.end(),
                  std::string(kCaptureHandTrackingExtensionName)) !=
        capture_extensions.end();
    const bool body_tracking_enabled =
        std::find(capture_extensions.begin(), capture_extensions.end(),
                  std::string(kCaptureBodyTrackingExtensionName)) !=
        capture_extensions.end();
    const bool face_tracking_enabled =
        std::find(capture_extensions.begin(), capture_extensions.end(),
                  std::string(kCaptureFaceTrackingExtensionName)) !=
        capture_extensions.end();
    bool capture_known = false;
    bool eye_gaze_supported = false;
    bool hand_tracking_supported = false;
    bool body_tracking_supported = false;
    bool face_tracking_supported = false;
    {
        XrSystemEyeGazeInteractionPropertiesEXT eye_props{
            XR_TYPE_SYSTEM_EYE_GAZE_INTERACTION_PROPERTIES_EXT};
        XrSystemHandTrackingPropertiesEXT hand_props{
            XR_TYPE_SYSTEM_HAND_TRACKING_PROPERTIES_EXT};
        XrSystemBodyTrackingPropertiesFB body_props{
            XR_TYPE_SYSTEM_BODY_TRACKING_PROPERTIES_FB};
        // M5 face tracking (docs/M5-FACE-TRACKING.md): the v2
        // properties carry two support flags — visual (the face
        // cameras) and audio (microphone-inferred motion). Only
        // the visual one is read: this shell never wants audio
        // face tracking, and the extension is never asked for it.
        XrSystemFaceTrackingProperties2FB face_props{
            XR_TYPE_SYSTEM_FACE_TRACKING_PROPERTIES2_FB};
        // Chain head first: each struct's next points at the
        // previous head, so the last enabled one leads.
        void* chain = nullptr;
        if (face_tracking_enabled) {
            face_props.next = chain;
            chain = &face_props;
        }
        if (body_tracking_enabled) {
            body_props.next = chain;
            chain = &body_props;
        }
        if (hand_tracking_enabled) {
            hand_props.next = chain;
            chain = &hand_props;
        }
        if (eye_gaze_enabled) {
            eye_props.next = chain;
            chain = &eye_props;
        }
        XrSystemProperties props{XR_TYPE_SYSTEM_PROPERTIES};
        props.next = chain;
        if (XR_SUCCEEDED(xrGetSystemProperties(instance, system_id, &props))) {
            g_state.system_name = props.systemName;
            capture_known = true;
            eye_gaze_supported =
                eye_gaze_enabled && eye_props.supportsEyeGazeInteraction != 0;
            hand_tracking_supported =
                hand_tracking_enabled && hand_props.supportsHandTracking != 0;
            body_tracking_supported =
                body_tracking_enabled && body_props.supportsBodyTracking != 0;
            face_tracking_supported =
                face_tracking_enabled &&
                face_props.supportsVisualFaceTracking != 0;
        }
        XrInstanceProperties instance_props{XR_TYPE_INSTANCE_PROPERTIES};
        if (XR_SUCCEEDED(xrGetInstanceProperties(instance, &instance_props))) {
            g_state.runtime_name = instance_props.runtimeName;
        }
    }

    // 4. Enable2 entry points (via xrGetInstanceProcAddr — the
    // loader does not export them).
    PFN_xrGetVulkanGraphicsRequirementsKHR get_requirements = nullptr;
    PFN_xrCreateVulkanInstanceKHR create_vk_instance = nullptr;
    PFN_xrGetVulkanGraphicsDeviceKHR get_vk_device = nullptr;
    PFN_xrCreateVulkanDeviceKHR create_vk_device = nullptr;
    PFN_xrGetVulkanInstanceExtensionsKHR get_instance_exts = nullptr;
    PFN_xrGetVulkanDeviceExtensionsKHR get_device_exts = nullptr;
    if (!load_proc(instance, "xrGetVulkanGraphicsRequirementsKHR",
                   &get_requirements) ||
        !load_proc(instance, "xrCreateVulkanInstanceKHR",
                   &create_vk_instance) ||
        !load_proc(instance, "xrGetVulkanGraphicsDeviceKHR",
                   &get_vk_device) ||
        !load_proc(instance, "xrCreateVulkanDeviceKHR",
                   &create_vk_device) ||
        !load_proc(instance, "xrGetVulkanInstanceExtensionsKHR",
                   &get_instance_exts) ||
        !load_proc(instance, "xrGetVulkanDeviceExtensionsKHR",
                   &get_device_exts)) {
        const AttachResult out = error_result(
            "Runtime lacks the XR_KHR_vulkan_enable2 entry points");
        cleanup_state();
        return out;
    }

    // 5. Graphics requirements: this shell speaks Vulkan 1.1.
    XrGraphicsRequirementsVulkanKHR requirements{
        XR_TYPE_GRAPHICS_REQUIREMENTS_VULKAN_KHR};
    rc = get_requirements(instance, system_id, &requirements);
    if (XR_FAILED(rc)) {
        const AttachResult out =
            xr_error_result("xrGetVulkanGraphicsRequirementsKHR failed", rc);
        cleanup_state();
        return out;
    }
    const XrVersion want = XR_MAKE_VERSION(1, 1, 0);
    if (want < requirements.minApiVersionSupported ||
        want > requirements.maxApiVersionSupported) {
        const AttachResult out = error_result(
            "Runtime Vulkan version range does not include 1.1");
        cleanup_state();
        return out;
    }

    // 6. Vulkan instance through the loader (it adds the runtime's
    // required extensions to the create info we supply).
    std::vector<const char*> instance_ext_names;
    std::vector<std::string> owned_instance_exts;
    if (!required_instance_extensions(get_instance_exts, instance,
                                      system_id, &instance_ext_names,
                                      &owned_instance_exts)) {
        const AttachResult out = error_result(
            "xrGetVulkanInstanceExtensionsKHR failed");
        cleanup_state();
        return out;
    }
    VkApplicationInfo app_info{};
    app_info.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    app_info.pApplicationName = "Linkpoint Quest";
    app_info.applicationVersion = 1;
    app_info.pEngineName = "linkpoint-base";
    app_info.engineVersion = 1;
    app_info.apiVersion = VK_API_VERSION_1_1;
    VkInstanceCreateInfo vk_instance_info{};
    vk_instance_info.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    vk_instance_info.pApplicationInfo = &app_info;
    vk_instance_info.enabledExtensionCount =
        static_cast<uint32_t>(instance_ext_names.size());
    vk_instance_info.ppEnabledExtensionNames = instance_ext_names.data();
    XrVulkanInstanceCreateInfoKHR vk_create{
        XR_TYPE_VULKAN_INSTANCE_CREATE_INFO_KHR};
    vk_create.systemId = system_id;
    vk_create.pfnGetInstanceProcAddr = vkGetInstanceProcAddr;
    vk_create.vulkanCreateInfo = &vk_instance_info;
    VkInstance vk_instance = VK_NULL_HANDLE;
    VkResult vk_rc = VK_SUCCESS;
    rc = create_vk_instance(instance, &vk_create, &vk_instance, &vk_rc);
    if (XR_FAILED(rc)) {
        AttachResult out =
            xr_error_result("xrCreateVulkanInstanceKHR failed", rc);
        if (vk_rc != VK_SUCCESS) {
            out.has_vk_result = true;
            out.vk_result = static_cast<int32_t>(vk_rc);
        }
        cleanup_state();
        return out;
    }
    g_state.vk_instance = vk_instance;

    // 7. The runtime's physical device + a graphics queue family.
    VkPhysicalDevice vk_physical = VK_NULL_HANDLE;
    rc = get_vk_device(instance, system_id, vk_instance, &vk_physical);
    if (XR_FAILED(rc) || vk_physical == VK_NULL_HANDLE) {
        const AttachResult out = XR_SUCCEEDED(rc)
            ? error_result("xrGetVulkanGraphicsDeviceKHR returned no device")
            : xr_error_result("xrGetVulkanGraphicsDeviceKHR failed", rc);
        cleanup_state();
        return out;
    }
    g_state.vk_physical_device = vk_physical;
    uint32_t family_count = 0;
    vkGetPhysicalDeviceQueueFamilyProperties(vk_physical, &family_count,
                                             nullptr);
    uint32_t queue_family = 0;
    bool have_graphics_queue = false;
    if (family_count > 0) {
        std::vector<VkQueueFamilyProperties> families(family_count);
        vkGetPhysicalDeviceQueueFamilyProperties(
            vk_physical, &family_count, families.data());
        for (uint32_t i = 0; i < family_count; ++i) {
            if ((families[i].queueFlags & VK_QUEUE_GRAPHICS_BIT) != 0) {
                queue_family = i;
                have_graphics_queue = true;
                break;
            }
        }
    }
    if (!have_graphics_queue) {
        const AttachResult out =
            error_result("Physical device offers no graphics queue family");
        cleanup_state();
        return out;
    }
    g_state.queue_family_index = queue_family;

    // 8. Vulkan device through the loader (same required-extension
    // treatment as the instance).
    std::vector<const char*> device_ext_names;
    std::vector<std::string> owned_device_exts;
    if (!required_device_extensions(get_device_exts, instance, system_id,
                                    &device_ext_names, &owned_device_exts)) {
        const AttachResult out =
            error_result("xrGetVulkanDeviceExtensionsKHR failed");
        cleanup_state();
        return out;
    }
    const float queue_priority = 1.0f;
    VkDeviceQueueCreateInfo queue_info{};
    queue_info.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    queue_info.queueFamilyIndex = queue_family;
    queue_info.queueCount = 1;
    queue_info.pQueuePriorities = &queue_priority;
    VkDeviceCreateInfo vk_device_info{};
    vk_device_info.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    vk_device_info.queueCreateInfoCount = 1;
    vk_device_info.pQueueCreateInfos = &queue_info;
    vk_device_info.enabledExtensionCount =
        static_cast<uint32_t>(device_ext_names.size());
    vk_device_info.ppEnabledExtensionNames = device_ext_names.data();
    XrVulkanDeviceCreateInfoKHR vk_device_create{
        XR_TYPE_VULKAN_DEVICE_CREATE_INFO_KHR};
    vk_device_create.systemId = system_id;
    vk_device_create.pfnGetInstanceProcAddr = vkGetInstanceProcAddr;
    vk_device_create.vulkanPhysicalDevice = vk_physical;
    vk_device_create.vulkanCreateInfo = &vk_device_info;
    VkDevice vk_device = VK_NULL_HANDLE;
    vk_rc = VK_SUCCESS;
    rc = create_vk_device(instance, &vk_device_create, &vk_device, &vk_rc);
    if (XR_FAILED(rc)) {
        AttachResult out =
            xr_error_result("xrCreateVulkanDeviceKHR failed", rc);
        if (vk_rc != VK_SUCCESS) {
            out.has_vk_result = true;
            out.vk_result = static_cast<int32_t>(vk_rc);
        }
        cleanup_state();
        return out;
    }
    g_state.vk_device = vk_device;

    // The session's graphics queue (index 0 of the family the
    // binding used) — cached here so the copy step submits on it
    // without re-querying the device every frame.
    vkGetDeviceQueue(vk_device, queue_family, 0, &g_state.queue);

    // 9. The session, bound to the Vulkan device + graphics queue.
    XrGraphicsBindingVulkanKHR binding{
        XR_TYPE_GRAPHICS_BINDING_VULKAN_KHR};
    binding.instance = vk_instance;
    binding.physicalDevice = vk_physical;
    binding.device = vk_device;
    binding.queueFamilyIndex = queue_family;
    binding.queueIndex = 0;
    XrSessionCreateInfo session_info{XR_TYPE_SESSION_CREATE_INFO};
    session_info.next = &binding;
    session_info.systemId = system_id;
    XrSession session = XR_NULL_HANDLE;
    rc = xrCreateSession(instance, &session_info, &session);
    if (XR_FAILED(rc)) {
        const AttachResult out =
            xr_error_result("xrCreateSession failed", rc);
        cleanup_state();
        return out;
    }
    g_state.session = session;

    // The sampler reads these (xr_session_capture_facts) to decide
    // which sources to set up — the attach is the one place that
    // knows which capture extensions the instance enabled.
    g_state.capture_facts.known = capture_known;
    g_state.capture_facts.eye_gaze_enabled = eye_gaze_enabled;
    g_state.capture_facts.hand_tracking_enabled = hand_tracking_enabled;
    g_state.capture_facts.body_tracking_enabled = body_tracking_enabled;
    g_state.capture_facts.face_tracking_enabled = face_tracking_enabled;
    g_state.capture_facts.eye_gaze_supported = eye_gaze_supported;
    g_state.capture_facts.hand_tracking_supported = hand_tracking_supported;
    g_state.capture_facts.body_tracking_supported = body_tracking_supported;
    g_state.capture_facts.face_tracking_supported = face_tracking_supported;

    AttachResult out;
    out.kind = AttachKind::kAttached;
    out.runtime_name = g_state.runtime_name;
    out.system_name = g_state.system_name;
    out.capture_known = capture_known;
    out.eye_gaze_enabled = eye_gaze_enabled;
    out.hand_tracking_enabled = hand_tracking_enabled;
    out.body_tracking_enabled = body_tracking_enabled;
    out.face_tracking_enabled = face_tracking_enabled;
    out.eye_gaze_supported = eye_gaze_supported;
    out.hand_tracking_supported = hand_tracking_supported;
    out.body_tracking_supported = body_tracking_supported;
    out.face_tracking_supported = face_tracking_supported;
    return out;
}

SessionCallResult begin_xr_session() {
    if (g_state.session == XR_NULL_HANDLE) {
        return call_error("No OpenXR session attached — attach first");
    }
    if (g_state.begun) {
        return call_error("OpenXR session is already begun");
    }
    XrSessionBeginInfo begin_info{XR_TYPE_SESSION_BEGIN_INFO};
    begin_info.primaryViewConfigurationType =
        XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO;
    const XrResult rc = xrBeginSession(g_state.session, &begin_info);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrBeginSession failed", rc);
    }
    g_state.begun = true;
    SessionCallResult out;
    out.kind = AttachKind::kAttached;
    return out;
}

SessionCallResult end_xr_session() {
    if (g_state.session == XR_NULL_HANDLE) {
        return call_error("No OpenXR session attached — attach first");
    }
    if (!g_state.begun) {
        return call_error("OpenXR session is not begun");
    }
    const XrResult rc = xrEndSession(g_state.session);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrEndSession failed", rc);
    }
    g_state.begun = false;
    SessionCallResult out;
    out.kind = AttachKind::kAttached;
    return out;
}

SessionCallResult detach_xr_session() {
    if (g_state.session == XR_NULL_HANDLE &&
        g_state.instance == XR_NULL_HANDLE) {
        SessionCallResult out;
        out.kind = AttachKind::kAttached;  // nothing attached: nothing to do
        return out;
    }
    if (g_state.begun) {
        const XrResult rc = xrEndSession(g_state.session);
        if (XR_FAILED(rc)) {
            // The session is still torn down below; the end failure
            // is reported, not hidden.
            SessionCallResult out = call_xr_error(
                "xrEndSession failed during detach", rc);
            cleanup_state();
            return out;
        }
        g_state.begun = false;
    }
    cleanup_state();
    SessionCallResult out;
    out.kind = AttachKind::kAttached;
    return out;
}

bool xr_session_attached() {
    return g_state.session != XR_NULL_HANDLE;
}

XrSessionHandles xr_session_handles() {
    XrSessionHandles out;
    out.instance = g_state.instance;
    out.system_id = g_state.system_id;
    out.session = g_state.session;
    return out;
}

XrVulkanHandles xr_session_vulkan_handles() {
    XrVulkanHandles out;
    out.instance = g_state.vk_instance;
    out.physical_device = g_state.vk_physical_device;
    out.device = g_state.vk_device;
    out.queue_family_index = g_state.queue_family_index;
    out.queue = g_state.queue;
    return out;
}

XrCaptureFacts xr_session_capture_facts() {
    return g_state.capture_facts;
}

#else  // no OpenXR SDK at build time

AttachResult attach_xr_session() {
    AttachResult out;
    out.kind = AttachKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no session attach on this build";
    out.has_xr_result = false;
    out.has_vk_result = false;
    return out;
}

SessionCallResult begin_xr_session() {
    SessionCallResult out;
    out.kind = AttachKind::kError;
    out.reason =
        "No OpenXR session attached — the loader stub never attaches";
    return out;
}

SessionCallResult end_xr_session() {
    SessionCallResult out;
    out.kind = AttachKind::kError;
    out.reason =
        "No OpenXR session attached — the loader stub never attaches";
    return out;
}

SessionCallResult detach_xr_session() {
    SessionCallResult out;
    out.kind = AttachKind::kAttached;  // stub: nothing was ever attached
    return out;
}

bool xr_session_attached() { return false; }

#endif

}  // namespace lpquest
