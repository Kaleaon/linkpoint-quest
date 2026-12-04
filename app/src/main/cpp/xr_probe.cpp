// xr_probe.cpp — see xr_probe.h. Two builds:
//
//  * LINKPOINT_QUEST_HAVE_OPENXR: real probe against the OpenXR
//    loader (xrEnumerateInstanceExtensionProperties /
//    xrCreateInstance / xrGetSystem / xrGetSystemProperties /
//    xrGetInstanceProperties). Android + Quest is the target; this
//    code is written against the OpenXR 1.x spec (SDK 1.1.65, the
//    pin in docs/SEAM.md) and is UNVERIFIED-ON-DEVICE until it
//    runs on a Quest — it has never been compiled against the SDK
//    on the Linux development VM beyond the NDK compile check in
//    hidden_files/verify.sh, and the host test runs it against a
//    stock OpenXR loader with no runtime installed.
//  * otherwise: the honest no-runtime stub, same contract as the
//    trunk seam's NoRuntimeXrProbe.
#include "xr_probe.h"

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
#include <openxr/openxr.h>

#include <cstring>
#endif

namespace lpquest {

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

ProbeResult probe_openxr_runtime() {
    ProbeResult out;

    // 1. Instance extensions first: no instance needed, and the
    // eye-gaze fact comes from here. A failed enumeration leaves
    // extensions_known false — "unknown", never "absent".
    uint32_t count = 0;
    XrResult rc = xrEnumerateInstanceExtensionProperties(
        nullptr, 0, &count, nullptr);
    if (XR_SUCCEEDED(rc)) {
        if (count == 0) {
            out.extensions_known = true;
        } else {
            std::vector<XrExtensionProperties> props(
                count, {XR_TYPE_EXTENSION_PROPERTIES});
            rc = xrEnumerateInstanceExtensionProperties(
                nullptr, count, &count, props.data());
            if (XR_SUCCEEDED(rc)) {
                out.extensions_known = true;
                for (uint32_t i = 0; i < count; ++i) {
                    out.extensions.emplace_back(props[i].extensionName);
                }
            }
        }
    }

    // 2. Create an instance to learn the runtime name.
    XrInstance instance = XR_NULL_HANDLE;
    XrInstanceCreateInfo create_info{XR_TYPE_INSTANCE_CREATE_INFO};
    std::strncpy(create_info.applicationInfo.applicationName,
                 "Linkpoint Quest", XR_MAX_APPLICATION_NAME_SIZE - 1);
    create_info.applicationInfo.applicationVersion = 1;
    std::strncpy(create_info.applicationInfo.engineName, "linkpoint-base",
                 XR_MAX_ENGINE_NAME_SIZE - 1);
    create_info.applicationInfo.engineVersion = 1;
    create_info.applicationInfo.apiVersion = XR_CURRENT_API_VERSION;
    rc = xrCreateInstance(&create_info, &instance);
    if (XR_FAILED(rc)) {
        out.kind = (rc == XR_ERROR_RUNTIME_UNAVAILABLE ||
                    rc == XR_ERROR_RUNTIME_FAILURE)
                       ? ProbeKind::kAbsent
                       : ProbeKind::kError;
        out.reason = "xrCreateInstance failed";
        out.has_xr_result = true;
        out.xr_result = static_cast<int32_t>(rc);
        return out;
    }

    // 3. Ask for the HMD system and read its name + the runtime name.
    XrSystemGetInfo get_info{XR_TYPE_SYSTEM_GET_INFO};
    get_info.formFactor = XR_FORM_FACTOR_HEAD_MOUNTED_DISPLAY;
    XrSystemId system_id = XR_NULL_SYSTEM_ID;
    rc = xrGetSystem(instance, &get_info, &system_id);
    if (XR_SUCCEEDED(rc)) {
        XrSystemProperties props{XR_TYPE_SYSTEM_PROPERTIES};
        if (XR_SUCCEEDED(xrGetSystemProperties(instance, system_id, &props))) {
            out.system_name = props.systemName;
        }
        XrInstanceProperties instance_props{XR_TYPE_INSTANCE_PROPERTIES};
        if (XR_SUCCEEDED(
                xrGetInstanceProperties(instance, &instance_props))) {
            out.runtime_name = instance_props.runtimeName;
        }
        out.kind = ProbeKind::kPresent;
        out.has_xr_result = true;
        out.xr_result = static_cast<int32_t>(XR_SUCCESS);
    } else {
        out.kind = ProbeKind::kAbsent;
        out.reason = "No head-mounted display system found";
        out.has_xr_result = true;
        out.xr_result = static_cast<int32_t>(rc);
    }
    xrDestroyInstance(instance);
    return out;
}

#else  // no OpenXR SDK at build time

ProbeResult probe_openxr_runtime() {
    ProbeResult out;
    out.kind = ProbeKind::kAbsent;
    out.reason = "No XR runtime found on this device";
    out.has_xr_result = false;  // no native probe ran — no code invented
    return out;
}

#endif

}  // namespace lpquest
