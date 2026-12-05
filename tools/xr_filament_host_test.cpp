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
//
// Zero-copy part 2 adds the Engine checks to the same runs: with
// no platform the Engine create is Absent (real) / LoaderMissing
// (stub), a null-Engine destroy / SwapChain create is an error,
// and the acquired index is -1 everywhere — the created Engine
// path (Engine::create on the platform, SwapChain per XR view,
// acquire recording the index) is a first-run-on-hardware item
// like the rest.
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
    // Zero-copy part 2: the Engine step, with no platform to
    // build on — the create is Absent (never a made-up Engine),
    // a null-Engine destroy / SwapChain create is an error, and
    // no index was ever acquired. (The Engine functions are real
    // here: the host build defines LINKPOINT_QUEST_HAVE_FILAMENT_JNI
    // and links the same Builder symbols from the static libs —
    // one copy on host.)
    const FilamentEngineResult e = xr_filament_engine_create();
    check(e.kind == FilamentEngineKind::kAbsent,
          "real build: Engine create without a platform is Absent");
    check(!e.reason.empty(), "real build: Engine reason is non-empty");
    check(e.engine == 0, "real build: Absent Engine carries pointer 0");
    const FilamentPlatformCallResult ed = xr_filament_engine_destroy(0);
    check(!ed.ok, "real build: destroying a null Engine is an error");
    check(!ed.reason.empty(), "real build: null-Engine destroy reason is non-empty");
    const FilamentEngineSwapchainResult sc =
        xr_filament_engine_swapchain_create(0, 12345);
    check(sc.kind == FilamentEngineKind::kError,
          "real build: SwapChain create on a null Engine is an error");
    check(sc.swapchain == 0, "real build: failed SwapChain carries pointer 0");
    check(xr_filament_acquired_index(0) == -1,
          "real build: acquired index is -1 with no platform");
    check(xr_filament_acquired_index(99) == -1,
          "real build: acquired index is -1 for an out-of-range view");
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
    // Zero-copy part 2, stub: the Engine functions answer the
    // honest stub — create is LoaderMissing with the exact seam
    // reason, destroy of nothing succeeds (the platform stub's
    // convention), SwapChain create is LoaderMissing, and the
    // acquired index is -1.
    const FilamentEngineResult e = xr_filament_engine_create();
    check(e.kind == FilamentEngineKind::kLoaderMissing,
          "stub Engine create is LoaderMissing");
    check(std::strcmp(e.reason.c_str(),
                      "Built without the Filament JNI link (or the OpenXR SDK "
                      "or Filament headers) — no Engine on the XR platform") == 0,
          "stub Engine create reason matches the seam contract");
    check(e.engine == 0, "stub Engine carries pointer 0");
    const FilamentPlatformCallResult ed = xr_filament_engine_destroy(0);
    check(ed.ok, "stub Engine destroy succeeds");
    const FilamentEngineSwapchainResult sc =
        xr_filament_engine_swapchain_create(0, 12345);
    check(sc.kind == FilamentEngineKind::kLoaderMissing,
          "stub SwapChain create is LoaderMissing");
    check(sc.swapchain == 0, "stub SwapChain carries pointer 0");
    check(xr_filament_acquired_index(0) == -1,
          "stub acquired index is -1");
#endif

    std::printf("xr_filament_host_test: %d checks, %d failures\n",
                g_checks, g_failures);
    return g_failures == 0 ? 0 : 1;
}
