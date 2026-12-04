// xr_filament_host_test.cpp — host verification for the native
// Filament Vulkan platform (zero-copy, part 1).
//
// Runs on the Linux development VM, where there is no XR runtime
// and no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (neither LINKPOINT_QUEST_HAVE_OPENXR nor
//    LINKPOINT_QUEST_HAVE_FILAMENT): the shipped stub must answer
//    honestly — create is LoaderMissing with the exact seam reason
//    and no invented codes, destroy succeeds (nothing was ever
//    created), created() is false.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR
//    -DLINKPOINT_QUEST_HAVE_FILAMENT, linked against the stock
//    OpenXR loader shipped with Blender on this VM, the system
//    Vulkan loader, and the Filament 1.81.0 Linux static libs):
//    the attach fails first (no runtime here), so the real create
//    must answer honestly — Absent (no session to build the shared
//    context on), a non-empty reason, and no invented code;
//    a second create is still Absent (the first never created
//    anything), destroy without a created platform succeeds,
//    created() stays false, and the platform / shared-context
//    accessors are null.
//
// This proves the platform logic and its error mapping —
// including that the Filament 1.81.0 VulkanPlatform subclass
// links and constructs — but it does not prove the platform works
// on a Quest (UNVERIFIED-ON-DEVICE): the created path (shared
// context from a live session, createSwapChain / acquire /
// present against a live runtime, an Engine built on the
// platform) is a first-run-on-hardware item, and so is the
// render-target layout the customization assumes.
#include <cstdio>
#include <cstring>

#include "xr_filament.h"
#include "xr_session.h"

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

    // No session attaches on this VM (no runtime), so the
    // platform create has no Vulkan handles to build on.
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());

    const FilamentPlatformResult c = xr_filament_platform_create();
    std::printf("create kind=%d reason='%s' "
                "has_xr_result=%d xr_result=%d\n",
                static_cast<int>(c.kind), c.reason.c_str(),
                static_cast<int>(c.has_xr_result), c.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(c.kind == FilamentPlatformKind::kAbsent,
          "real build: create without an attached session is Absent");
    check(!c.reason.empty(), "real build: reason is non-empty");
    check(!c.has_xr_result || c.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
    check(!xr_filament_platform_created(),
          "real build: created() is false after a failed create");
    check(xr_filament_platform() == nullptr,
          "real build: platform accessor is null without a platform");
    check(xr_filament_shared_context() == nullptr,
          "real build: shared-context accessor is null without a platform");
    const FilamentPlatformResult c2 = xr_filament_platform_create();
    check(c2.kind == FilamentPlatformKind::kAbsent,
          "real build: re-create after failure answers the same kind");
    const FilamentPlatformCallResult d = xr_filament_platform_destroy();
    check(d.ok, "real build: destroy without a platform succeeds");
    check(!xr_filament_platform_created(),
          "real build: created() is false after destroy");
#else
    check(c.kind == FilamentPlatformKind::kLoaderMissing,
          "stub create is LoaderMissing");
    check(!c.has_xr_result,
          "stub create invents no XrResult code");
    check(std::strcmp(c.reason.c_str(),
                      "Built without the OpenXR SDK or Filament headers "
                      "(no Vulkan platform)") == 0,
          "stub create reason matches the seam contract");
    check(!xr_filament_platform_created(),
          "stub created() is false");
    const FilamentPlatformCallResult d = xr_filament_platform_destroy();
    check(d.ok, "stub destroy succeeds");
    const FilamentPlatformResult c2 = xr_filament_platform_create();
    check(c2.kind == FilamentPlatformKind::kLoaderMissing,
          "stub re-create is still LoaderMissing");
#endif

    std::printf("xr_filament_host_test: %d checks, %d failures\n",
                g_checks, g_failures);
    return g_failures == 0 ? 0 : 1;
}
