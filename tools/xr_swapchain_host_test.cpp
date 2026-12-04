// xr_swapchain_host_test.cpp — host verification for the native
// OpenXR swapchains.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — create is LoaderMissing with the exact
//    seam reason and no invented codes, acquire/wait/release are
//    errors, destroy succeeds (nothing was ever created), created()
//    is false.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the attach fails first (no runtime
//    here), so the real create must answer honestly — not Created,
//    a non-empty reason, and a real non-zero XrResult code when one
//    ran; acquire/wait/release without a created set are errors,
//    destroy without a created set succeeds, created() stays false.
//
// This proves the swapchain logic and its error mapping; it does not
// prove the swapchains work on a Quest (UNVERIFIED-ON-DEVICE) —
// the created path (view enumeration, format pick, image
// enumeration, acquire/wait/release against a live runtime) is a
// first-run-on-hardware item.
#include <cstdio>
#include <cstring>

#include "xr_session.h"
#include "xr_swapchain.h"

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
    // swapchain create has no session to build against.
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());

    const SwapchainResult c = create_xr_swapchains();
    std::printf("create kind=%d views=%zu reason='%s' "
                "has_xr_result=%d xr_result=%d\n",
                static_cast<int>(c.kind), c.views.size(), c.reason.c_str(),
                static_cast<int>(c.has_xr_result), c.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(c.kind == SwapchainKind::kError,
          "real build: create without an attached session is an Error");
    check(!c.reason.empty(), "real build: reason is non-empty");
    check(!c.has_xr_result || c.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
    check(c.views.empty(),
          "real build: a failed create reports no views");
#else
    check(c.kind == SwapchainKind::kLoaderMissing,
          "stub create is LoaderMissing");
    check(!c.has_xr_result,
          "stub create invents no XrResult code");
    check(std::strcmp(c.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no swapchains on this "
                      "build") == 0,
          "stub create reason matches the seam contract");
    check(c.views.empty(), "stub create reports no views");
#endif

    check(!xr_swapchains_created(), "created() is false after a failed create");

    // The image-handle accessor without a created set is !ok with a
    // reason and a zero handle — never a crash, never a fake
    // VkImage. The copy step (docs/M2-FILAMENT.md) only ever calls
    // it for an acquired image of a created set.
    const SwapchainImageHandle no_handle = xr_swapchain_image_handle(0, 0);
    check(!no_handle.ok && no_handle.handle == 0 && !no_handle.reason.empty(),
          "image handle without swapchains is !ok, zero, with a reason");
    const SwapchainImageHandle bad_view = xr_swapchain_image_handle(99, 0);
    check(!bad_view.ok && bad_view.handle == 0 && !bad_view.reason.empty(),
          "image handle with an out-of-range view is !ok, zero, with a reason");

    // acquire / wait / release without a created set are errors,
    // never a crash — and an out-of-range view is an error too.
    const SwapchainCallResult acquire = acquire_xr_swapchain_image(0);
    check(acquire.kind == SwapchainKind::kError && !acquire.reason.empty(),
          "acquire without swapchains is an error with a reason");
    check(acquire.image_index < 0,
          "a failed acquire reports no image index");
    const SwapchainCallResult wait = wait_xr_swapchain_image(0);
    check(wait.kind == SwapchainKind::kError && !wait.reason.empty(),
          "wait without swapchains is an error with a reason");
    const SwapchainCallResult release = release_xr_swapchain_image(0);
    check(release.kind == SwapchainKind::kError && !release.reason.empty(),
          "release without swapchains is an error with a reason");
    const SwapchainCallResult acquire_bad =
        acquire_xr_swapchain_image(99);
    check(acquire_bad.kind == SwapchainKind::kError &&
              !acquire_bad.reason.empty(),
          "acquire with an out-of-range view is an error with a reason");

    // destroy without a created set succeeds — nothing to destroy.
    const SwapchainCallResult destroy = destroy_xr_swapchains();
    check(destroy.kind == SwapchainKind::kCreated,
          "destroy without swapchains succeeds");
    check(!xr_swapchains_created(), "created() is false after destroy");

    // A second create after a failed first one runs again (no stuck
    // state from the failure) and answers the same way.
    const SwapchainResult c2 = create_xr_swapchains();
    check(c2.kind == c.kind, "re-create after failure answers the same kind");
    check(!xr_swapchains_created(), "created() is false after re-create failure");
    const SwapchainCallResult destroy2 = destroy_xr_swapchains();
    check(destroy2.kind == SwapchainKind::kCreated,
          "destroy after re-create failure succeeds");

    std::printf("xr_swapchain_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
