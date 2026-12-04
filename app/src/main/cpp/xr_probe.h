// xr_probe.h — native OpenXR runtime probe for linkpoint-quest.
//
// Mirrors the oculus shell's probe contract (same shape, Quest
// flavour): a probe returns a kind, never crashes, and never invents
// a native result code. has_xr_result is 0 unless a real OpenXR
// call produced the code.
//
// The extension list is enumerated separately from instance
// creation: xrEnumerateInstanceExtensionProperties needs no
// instance, and on a headset without a runtime it can fail while
// instance creation would also fail — either way the caller learns
// which fact is unknown. extensions_known is 0 when enumeration
// did not run, so "extension absent" is never confused with
// "enumeration never ran".
#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace lpquest {

enum class ProbeKind : int32_t {
    kPresent = 0,
    kAbsent = 1,
    kLoaderMissing = 2,
    kError = 3,
};

struct ProbeResult {
    ProbeKind kind = ProbeKind::kAbsent;
    std::string runtime_name;  // set only for kPresent
    std::string system_name;   // headset/system name, only for kPresent
    std::vector<std::string> extensions;  // instance extensions, when enumerated
    bool extensions_known = false;
    std::string reason;  // human text for absent / missing / error
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// Probes for an OpenXR runtime and a head-mounted display system.
// With LINKPOINT_QUEST_HAVE_OPENXR (a real OpenXR SDK at build
// time) this enumerates instance extensions, creates an instance,
// asks for the HMD system and reads its name. Without the SDK it
// returns the honest shipped-stub answer: kAbsent, "No XR runtime
// found on this device", no code — the same contract as the trunk
// seam's NoRuntimeXrProbe. Never throws.
ProbeResult probe_openxr_runtime();

// The eye-gaze extension the M1 probe looks for (XR_EXT_eye_gaze_interaction,
// OpenXR 1.x spec). Kept as a plain string here so the JNI layer and
// the Kotlin side can compare without depending on the SDK headers.
inline const char* kEyeGazeExtensionName = "XR_EXT_eye_gaze_interaction";

}  // namespace lpquest
