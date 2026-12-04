// xr_probe_host_test.cpp — host verification for the native OpenXR probe.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer the honest no-runtime result — Absent, the exact
//    seam reason, no invented XrResult code, extensions unknown.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM): the real
//    probe must run without crashing and answer honestly — not
//    Present (there is no runtime here), a non-empty reason, and a
//    real non-zero XrResult code when one ran.
//
// This proves the probe logic and its error mapping; it does not
// prove the probe works on a Quest (UNVERIFIED-ON-DEVICE).
#include <cstdio>
#include <cstring>

#include "xr_probe.h"

namespace {
int g_checks = 0;
int g_failures = 0;

void check(bool ok, const char* what) {
    ++g_checks;
    if (!ok) {
        ++g_failures;
        std::printf("FAIL: %s\n", what);
    } else {
        std::printf("PASS %s\n", what);
    }
}
}  // namespace

int main() {
    using namespace lpquest;
    const ProbeResult p = probe_openxr_runtime();

    std::printf("probe kind=%d runtime='%s' system='%s' extensions_known=%d "
                "extensions=%zu reason='%s' has_xr_result=%d xr_result=%d\n",
                static_cast<int>(p.kind), p.runtime_name.c_str(),
                p.system_name.c_str(), static_cast<int>(p.extensions_known),
                p.extensions.size(), p.reason.c_str(),
                static_cast<int>(p.has_xr_result), p.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(p.kind != ProbeKind::kPresent,
          "real build: no runtime here, never Present");
    check(!p.reason.empty(), "real build: reason is non-empty");
    check(!p.has_xr_result || p.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
    check(p.kind == ProbeKind::kAbsent || p.kind == ProbeKind::kError,
          "real build: kind is Absent or Error");
    for (const std::string& ext : p.extensions) {
        check(!ext.empty(), "real build: enumerated extension names are non-empty");
    }
#else
    check(p.kind == ProbeKind::kAbsent, "stub probe is Absent");
    check(!p.has_xr_result, "stub probe invents no XrResult code");
    check(std::strcmp(p.reason.c_str(),
                      "No XR runtime found on this device") == 0,
          "stub probe reason matches the seam contract");
    check(p.runtime_name.empty() && p.system_name.empty(),
          "stub probe names no runtime or system");
    check(!p.extensions_known && p.extensions.empty(),
          "stub probe reports extensions unknown, never absent");
#endif

    std::printf("xr_probe_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
