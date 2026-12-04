// xr_frame_host_test.cpp — host verification for the native
// OpenXR frame loop.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — create / wait / begin / locate / end /
//    poll are LoaderMissing with the exact seam reason and no
//    invented codes, destroy succeeds (nothing was ever created),
//    spaces_created() / frame_begun() are false.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the attach fails first (no runtime
//    here), so the real create must answer honestly — not Ok, a
//    non-empty reason, and a real non-zero XrResult code when one
//    ran; wait / begin / locate / end / poll without an attached
//    session are errors, destroy without created spaces succeeds,
//    spaces_created() stays false.
//
// This proves the frame-loop logic and its error mapping; it does
// not prove the loop works on a Quest (UNVERIFIED-ON-DEVICE) —
// the live path (wait / begin / locate / end against a running
// session, the projection layer, the event drain) is a
// first-run-on-hardware item.
#include <cstdio>
#include <cstring>

#include "xr_frame.h"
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

    // No session attaches on this VM (no runtime), so the frame
    // loop has no session to run against.
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());

    const FrameCallResult create = create_xr_frame_spaces();
    std::printf("create kind=%d reason='%s' has_xr_result=%d xr_result=%d\n",
                static_cast<int>(create.kind), create.reason.c_str(),
                static_cast<int>(create.has_xr_result), create.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(create.kind == FrameKind::kError,
          "real build: create spaces without an attached session is an Error");
    check(!create.reason.empty(), "real build: reason is non-empty");
    check(!create.has_xr_result || create.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
#else
    check(create.kind == FrameKind::kLoaderMissing,
          "stub create spaces is LoaderMissing");
    check(!create.has_xr_result,
          "stub create spaces invents no XrResult code");
    check(std::strcmp(create.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no frame loop on this "
                      "build") == 0,
          "stub create spaces reason matches the seam contract");
#endif

    check(!xr_frame_spaces_created(),
          "spaces_created() is false after a failed create");
    check(!xr_frame_begun(), "frame_begun() is false after a failed create");

    // wait / begin / locate / end / poll without a session (real)
    // or without the SDK (stub) are errors / loader-missing —
    // never a crash, never a fake frame.
    const FrameWaitResult wait = wait_xr_frame();
    std::printf("wait kind=%d should_render=%d reason='%s'\n",
                static_cast<int>(wait.kind),
                static_cast<int>(wait.should_render), wait.reason.c_str());
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(wait.kind == FrameKind::kError,
          "real build: wait without a session is an Error");
    check(!wait.should_render,
          "real build: a failed wait never claims should_render");
#else
    check(wait.kind == FrameKind::kLoaderMissing,
          "stub wait is LoaderMissing");
    check(!wait.has_xr_result, "stub wait invents no XrResult code");
#endif

    const FrameCallResult begin = begin_xr_frame();
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(begin.kind == FrameKind::kError && !begin.reason.empty(),
          "real build: begin without a session is an error with a reason");
#else
    check(begin.kind == FrameKind::kLoaderMissing,
          "stub begin is LoaderMissing");
#endif

    const FrameViewsResult locate = locate_xr_views(12345);
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(locate.kind == FrameKind::kError && !locate.reason.empty(),
          "real build: locate without a session is an error with a reason");
#else
    check(locate.kind == FrameKind::kLoaderMissing,
          "stub locate is LoaderMissing");
#endif
    check(locate.views.empty(),
          "a failed locate reports no views");

    const FrameCallResult end = end_xr_frame(0, 0, true);
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(end.kind == FrameKind::kError && !end.reason.empty(),
          "real build: end without a begun frame is an error with a reason");
#else
    check(end.kind == FrameKind::kLoaderMissing,
          "stub end is LoaderMissing");
#endif
    const FrameCallResult end_empty = end_xr_frame(-1, -1, false);
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(end_empty.kind == FrameKind::kError && !end_empty.reason.empty(),
          "real build: empty end without a begun frame is an error too");
#else
    check(end_empty.kind == FrameKind::kLoaderMissing,
          "stub empty end is LoaderMissing");
#endif

    const FrameEventsResult events = poll_xr_events();
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(events.kind == FrameKind::kError && !events.reason.empty(),
          "real build: poll without a session is an error with a reason");
#else
    check(events.kind == FrameKind::kLoaderMissing,
          "stub poll is LoaderMissing");
#endif
    check(events.state == FrameSessionState::kNone,
          "a failed poll reports no session state");

    // destroy without created spaces succeeds — nothing to destroy.
    const FrameCallResult destroy = destroy_xr_frame_spaces();
    check(destroy.kind == FrameKind::kOk,
          "destroy without spaces succeeds");
    check(!xr_frame_spaces_created(), "spaces_created() is false after destroy");

    // A second create after a failed first one runs again (no stuck
    // state from the failure) and answers the same way.
    const FrameCallResult create2 = create_xr_frame_spaces();
    check(create2.kind == create.kind,
          "re-create after failure answers the same kind");
    check(!xr_frame_spaces_created(),
          "spaces_created() is false after re-create failure");
    const FrameCallResult destroy2 = destroy_xr_frame_spaces();
    check(destroy2.kind == FrameKind::kOk,
          "destroy after re-create failure succeeds");

    std::printf("xr_frame_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
