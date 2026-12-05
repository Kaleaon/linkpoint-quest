// xr_quad_host_test.cpp — host verification for the native quad-layer swapchain.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — create is LoaderMissing with the exact
//    seam reason and no invented XrResult code, acquire is an error,
//    destroy is a no-op.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the attach fails first (no runtime
//    here), so the real create must answer honestly — not Created, a
//    non-empty reason, and a real XrResult code only when an OpenXR
//    call produced one; destroy without a create is a no-op.
//
// The pure helpers (format decision, placeholder pixels) run in
// both builds — they need no runtime, no device, and no session, so
// the host test covers them fully here. The Vulkan upload path
// itself (staging buffer + barriers + vkCmdCopyBufferToImage) and
// the quad layer in xrEndFrame need a live session + quad
// swapchain, so they are first-run-on-hardware items
// (UNVERIFIED-ON-DEVICE).
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <vector>

#include "xr_frame.h"
#include "xr_quad.h"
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

struct Rgba {
    uint8_t r;
    uint8_t g;
    uint8_t b;
    uint8_t a;
};

Rgba pixel_at(const std::vector<uint8_t>& pixels, uint32_t width,
              uint32_t x, uint32_t y) {
    const size_t offset = (static_cast<size_t>(y) * width + x) * 4;
    return Rgba{pixels[offset], pixels[offset + 1], pixels[offset + 2],
                pixels[offset + 3]};
}

bool is(const Rgba& p, uint8_t r, uint8_t g, uint8_t b, uint8_t a) {
    return p.r == r && p.g == g && p.b == b && p.a == a;
}

bool in_range(uint8_t v, uint8_t lo, uint8_t hi) { return v >= lo && v <= hi; }
}  // namespace

int main() {
    using namespace lpquest;

    // --- Pure helper: format decision (both builds). ---
    check(quad_format_supported(43),
          "R8G8B8A8_SRGB (43) is a supported quad format");
    check(quad_format_supported(50),
          "B8G8R8A8_SRGB (50) is a supported quad format");
    check(!quad_format_supported(100),
          "R32_SFLOAT (100) is not a supported quad format");
    check(!quad_format_supported(37),
          "R8G8B8A8_UNORM (37) is not a supported quad format");
    check(!quad_format_supported(0), "format 0 is not supported");

    // --- Pure helper: placeholder pixels, default panel 1024x512 (both builds). ---
    // Title "LINKPOINT", scale 6: advance 36, width 9*36-6 = 318,
    // x0 = (1024-318)/2 = 353, y0 = 512/4 = 128. Subtitle "LOGIN",
    // scale 4: advance 24, width 5*24-4 = 116, x0 = (1024-116)/2 =
    // 454, y0 = 128 + 42 + 16 + 24 = 210. Rule at y = 186.
    {
        std::vector<uint8_t> pixels(1024u * 512u * 4u, 0);
        quad_panel_pixels(1024, 512, pixels.data());
        const Rgba border{45, 212, 191, 255};
        const Rgba title{235, 240, 245, 255};
        check(is(pixel_at(pixels, 1024, 0, 0), border.r, border.g,
                 border.b, border.a),
              "panel top-left corner is the accent border");
        check(is(pixel_at(pixels, 1024, 1023, 511), border.r, border.g,
                 border.b, border.a),
              "panel bottom-right corner is the accent border");
        check(is(pixel_at(pixels, 1024, 512, 2), border.r, border.g,
                 border.b, border.a),
              "panel top edge is the accent border");
        // 'L' of LINKPOINT: left column set, second column clear.
        check(is(pixel_at(pixels, 1024, 353, 128), title.r, title.g,
                 title.b, title.a),
              "panel title 'L' left column is title text");
        check(!is(pixel_at(pixels, 1024, 353 + 6, 128), title.r, title.g,
                  title.b, title.a),
              "panel title 'L' second column is background, not text");
        // 'L' bottom row is all set.
        check(is(pixel_at(pixels, 1024, 353 + 24, 128 + 36), title.r,
                 title.g, title.b, title.a),
              "panel title 'L' bottom row is title text");
        // 'I' (second glyph, x = 353+36 = 389): row 0 is 01110.
        check(!is(pixel_at(pixels, 1024, 389, 128), title.r, title.g,
                  title.b, title.a),
              "panel title 'I' first column is background, not text");
        check(is(pixel_at(pixels, 1024, 389 + 6, 128), title.r, title.g,
                 title.b, title.a),
              "panel title 'I' second column is title text");
        // Rule under the title (y = 186, 2 px) and clear below it.
        check(is(pixel_at(pixels, 1024, 400, 186), 24, 90, 84, 255),
              "panel rule under the title is the rule colour");
        check(!is(pixel_at(pixels, 1024, 400, 188), 24, 90, 84, 255),
              "panel below the rule is background, not rule");
        // 'L' of LOGIN (subtitle, teal): x0 = 454, y0 = 210.
        check(is(pixel_at(pixels, 1024, 454, 210), border.r, border.g,
                 border.b, border.a),
              "panel subtitle 'L' is subtitle text");
        // 'O' (second glyph, x = 454+24 = 478): row 0 is 01110.
        check(!is(pixel_at(pixels, 1024, 478, 210), border.r, border.g,
                  border.b, border.a),
              "panel subtitle 'O' first column is background, not text");
        check(is(pixel_at(pixels, 1024, 478 + 4, 210), border.r, border.g,
                 border.b, border.a),
              "panel subtitle 'O' second column is subtitle text");
        // Gradient: near the top, near the middle, near the bottom.
        const Rgba near_top = pixel_at(pixels, 1024, 100, 5);
        check(in_range(near_top.r, 25, 26) && in_range(near_top.g, 33, 34) &&
                  in_range(near_top.b, 50, 51) && near_top.a == 255,
              "panel gradient near the top is the top colour");
        const Rgba middle = pixel_at(pixels, 1024, 512, 256);
        check(in_range(middle.r, 18, 21) && in_range(middle.g, 24, 27) &&
                  in_range(middle.b, 36, 38) && middle.a == 255,
              "panel gradient in the middle is between the two colours");
        const Rgba near_bottom = pixel_at(pixels, 1024, 100, 506);
        check(in_range(near_bottom.r, 13, 14) &&
                  in_range(near_bottom.g, 17, 18) &&
                  in_range(near_bottom.b, 23, 24) && near_bottom.a == 255,
              "panel gradient near the bottom is the bottom colour");
        // Inside the border but outside the text is gradient, never
        // border and never text.
        const Rgba plain = pixel_at(pixels, 1024, 100, 100);
        check(!is(plain, border.r, border.g, border.b, border.a) &&
                  !is(plain, title.r, title.g, title.b, title.a),
              "panel plain area is gradient, not border or text");
    }

    // --- Pure helper: a small panel still gets gradient + border, no text. ---
    {
        std::vector<uint8_t> pixels(64u * 32u * 4u, 0);
        quad_panel_pixels(64, 32, pixels.data());
        check(is(pixel_at(pixels, 64, 0, 0), 45, 212, 191, 255),
              "small panel corner is the accent border");
        const Rgba middle = pixel_at(pixels, 64, 32, 16);
        check(in_range(middle.r, 18, 21) && in_range(middle.g, 24, 27) &&
                  in_range(middle.b, 36, 38) && middle.a == 255,
              "small panel middle is gradient, with no text drawn");
    }

    // --- The quad swapchain itself, on this VM (no runtime, no session). ---
    check(!xr_quad_created(), "no quad swapchain is created at start");
    const QuadViewFacts no_view = xr_quad_view();
    check(!no_view.ok && !no_view.reason.empty(),
          "quad view without a swapchain is not ok, with a reason");
    const QuadCallResult acquire_first = acquire_fill_release_quad_image();
    check(acquire_first.kind == QuadKind::kError &&
              !acquire_first.reason.empty(),
          "acquire without a quad swapchain is an error, with a reason");
    // The with-pixels entry (M4 step 4 — the live form's pixels):
    // without a swapchain it answers the same error, whether the
    // buffer is null or a full frame — the swapchain check fires
    // first, so a sized buffer never reaches the upload.
    const QuadCallResult acquire_pixels_null =
        acquire_fill_release_quad_image_with_pixels(nullptr, 0);
    check(acquire_pixels_null.kind == QuadKind::kError &&
              !acquire_pixels_null.reason.empty(),
          "acquire with pixels but without a quad swapchain is an "
          "error, with a reason");
    {
        std::vector<uint8_t> pixels(1024u * 512u * 4u, 0);
        const QuadCallResult acquire_pixels_sized =
            acquire_fill_release_quad_image_with_pixels(pixels.data(),
                                                        pixels.size());
        check(acquire_pixels_sized.kind == QuadKind::kError &&
                  !acquire_pixels_sized.reason.empty(),
              "acquire with a sized pixel buffer but no quad swapchain "
              "is an error, with a reason");
    }
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());
    const QuadResult created = create_xr_quad_swapchain(1024, 512);
    std::printf("create kind=%d reason='%s' has_xr_result=%d xr_result=%d\n",
                static_cast<int>(created.kind), created.reason.c_str(),
                static_cast<int>(created.has_xr_result),
                created.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(created.kind == QuadKind::kError,
          "real build: create without an attached session is an error");
    check(!created.reason.empty(), "real build: reason is non-empty");
    check(!created.has_xr_result || created.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
#else
    check(created.kind == QuadKind::kLoaderMissing,
          "stub create is LoaderMissing");
    check(!created.has_xr_result,
          "stub create invents no XrResult code");
    check(std::strcmp(created.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no quad panel on this "
                      "build") == 0,
          "stub create reason matches the seam contract");
#endif

    // endFrame with a quad layer but no session is the session
    // error, not a quad error — the quad parameter reaches the
    // frame loop's validation without a crash.
    {
        XrQuadLayer quad;
        quad.image_index = 0;
        quad.position[0] = 0.0;
        quad.position[1] = 0.0;
        quad.position[2] = -1.2;
        quad.orientation[0] = 0.0;
        quad.orientation[1] = 0.0;
        quad.orientation[2] = 0.0;
        quad.orientation[3] = 1.0;
        quad.width_m = 0.9;
        quad.height_m = 0.45;
        const FrameCallResult end = end_xr_frame(0, 0, true, &quad);
        check((end.kind == FrameKind::kError ||
               end.kind == FrameKind::kLoaderMissing) &&
                  !end.reason.empty(),
              "endFrame with a quad layer but no session is an error "
              "(real) or loader-missing (stub)");
    }

    // destroy without a create is a no-op, never a crash — and a
    // second create after it answers the same way (no stuck state).
    const QuadCallResult destroyed = destroy_xr_quad_swapchain();
    check(destroyed.kind == QuadKind::kCreated,
          "destroy without a create succeeds");
    check(!xr_quad_created(), "no quad swapchain is created after destroy");
    const QuadResult created2 = create_xr_quad_swapchain(1024, 512);
    check(created2.kind == created.kind,
          "re-create after destroy answers the same kind");
    destroy_xr_quad_swapchain();

    std::printf("xr_quad_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
