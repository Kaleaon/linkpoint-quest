// xr_copy_host_test.cpp — host verification for the native copy.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — copy is LoaderMissing with the exact
//    seam reason and no invented VkResult code, destroy is a no-op.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the attach fails first (no runtime
//    here), so the real copy must answer honestly — not Copied, a
//    non-empty reason, and a real VkResult code only when a Vulkan
//    call produced one; destroy without a copy is a no-op.
//
// The pure helpers (format decision, swizzle, request validation)
// run in both builds — they need no runtime, no device, and no
// session, so the host test covers them fully here. The Vulkan
// upload path itself (staging buffer + barriers +
// vkCmdCopyBufferToImage) needs a live session + swapchains, so it
// is a first-run-on-hardware item (UNVERIFIED-ON-DEVICE).
#include <cstdint>
#include <cstdio>
#include <cstring>

#include "xr_copy.h"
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

    // --- Pure helpers: format decision (both builds). ---
    check(copy_format_supported(43),
          "R8G8B8A8_SRGB (43) is a supported copy format");
    check(copy_format_supported(50),
          "B8G8R8A8_SRGB (50) is a supported copy format");
    check(!copy_format_supported(100),
          "R32_SFLOAT (100) is not a supported copy format");
    check(!copy_format_supported(37),
          "R8G8B8A8_UNORM (37) is not a supported copy format");
    check(!copy_format_supported(0), "format 0 is not supported");
    check(!copy_needs_swizzle(43),
          "R8G8B8A8_SRGB needs no swizzle — bytes transfer as-is");
    check(copy_needs_swizzle(50),
          "B8G8R8A8_SRGB needs the R<->B swizzle");
    check(!copy_needs_swizzle(37),
          "an unsupported format never claims a swizzle");

    // --- Pure helper: the swizzle (both builds). ---
    {
        const uint8_t src[8] = {1, 2, 3, 4, 5, 6, 7, 8};
        uint8_t dst[8] = {0, 0, 0, 0, 0, 0, 0, 0};
        swizzle_rgba_to_bgra(dst, src, 2);
        check(dst[0] == 3 && dst[1] == 2 && dst[2] == 1 && dst[3] == 4 &&
                  dst[4] == 7 && dst[5] == 6 && dst[6] == 5 && dst[7] == 8,
              "swizzle swaps R and B, keeps G and A, per pixel");
        uint8_t empty_dst[4] = {9, 9, 9, 9};
        swizzle_rgba_to_bgra(empty_dst, src, 0);
        check(empty_dst[0] == 9 && empty_dst[3] == 9,
              "swizzle of zero pixels writes nothing");
    }

    // --- Pure helper: request validation against a fabricated view. ---
    {
        SwapchainView view;
        view.width = 100;
        view.height = 50;
        view.format = 43;
        view.image_count = 3;
        const uint8_t pixels[100 * 50 * 4] = {0};
        check(validate_copy_request(view, 100, 50, 43, pixels).kind ==
                  CopyKind::kCopied,
              "validate accepts a matching request");
        check(validate_copy_request(view, 101, 50, 43, pixels).kind ==
                  CopyKind::kError,
              "validate rejects a width mismatch");
        check(validate_copy_request(view, 100, 51, 43, pixels).kind ==
                  CopyKind::kError,
              "validate rejects a height mismatch");
        check(validate_copy_request(view, 0, 50, 43, pixels).kind ==
                  CopyKind::kError,
              "validate rejects an empty width");
        check(validate_copy_request(view, 100, 50, 50, pixels).kind ==
                  CopyKind::kError,
              "validate rejects a format that differs from the view");
        check(validate_copy_request(view, 100, 50, 37, pixels).kind ==
                  CopyKind::kError,
              "validate rejects an unsupported format");
        check(validate_copy_request(view, 100, 50, 43, nullptr).kind ==
                  CopyKind::kError,
              "validate rejects null pixels");
        SwapchainView bgra_view = view;
        bgra_view.format = 50;
        check(validate_copy_request(bgra_view, 100, 50, 50, pixels).kind ==
                  CopyKind::kCopied,
              "validate accepts the BGRA view with its own format");
    }

    // --- The copy itself, on this VM (no runtime, no session). ---
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());
    const uint8_t pixels[16] = {0};
    const CopyResult c =
        copy_rgba_to_swapchain_image(0, 0, pixels, 2, 2, 43);
    std::printf("copy kind=%d reason='%s' has_vk_result=%d vk_result=%d\n",
                static_cast<int>(c.kind), c.reason.c_str(),
                static_cast<int>(c.has_vk_result), c.vk_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(c.kind == CopyKind::kAbsent,
          "real build: copy without an attached session is Absent");
    check(!c.reason.empty(), "real build: reason is non-empty");
    check(!c.has_vk_result || c.vk_result != 0,
          "real build: a carried VkResult is a real non-zero code");
#else
    check(c.kind == CopyKind::kLoaderMissing,
          "stub copy is LoaderMissing");
    check(!c.has_vk_result,
          "stub copy invents no VkResult code");
    check(std::strcmp(c.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no copy on this build") == 0,
          "stub copy reason matches the seam contract");
#endif

    // destroy without a copy is a no-op, never a crash — and a
    // second copy after it answers the same way (no stuck state).
    destroy_xr_copy();
    const CopyResult c2 =
        copy_rgba_to_swapchain_image(0, 0, pixels, 2, 2, 43);
    check(c2.kind == c.kind, "re-copy after destroy answers the same kind");
    destroy_xr_copy();

    std::printf("xr_copy_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
