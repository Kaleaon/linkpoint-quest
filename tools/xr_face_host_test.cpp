// xr_face_host_test.cpp — host verification for the native
// per-frame face tracking sampling.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — create / sample are LoaderMissing with
//    the exact seam reason and no invented codes, destroy succeeds
//    (nothing was ever created), xr_face_tracker_created() is false.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the attach fails first (no runtime
//    here), so the real create must answer honestly — not Ok, a
//    non-empty reason, and a real non-zero XrResult code when one
//    ran; sample without a created tracker is an error, destroy
//    without a created tracker succeeds, xr_face_tracker_created()
//    stays false, and the attach's capture facts read unknown.
//
// This proves the tracker logic and its error mapping; it does not
// prove sampling works on a Quest Pro (UNVERIFIED-ON-DEVICE) — the
// live path (xrCreateFaceTracker2FB against a running session) is
// a first-run-on-hardware item.
#include <cstdio>
#include <cstring>

#include "xr_face.h"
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

    // --- Pure facts: the same in both builds. -------------------
    check(kFaceWeightCount == 70,
          "face weight count is the spec's 70");
    check(kFaceConfidenceCount == 2,
          "face confidence count is the spec's 2");
    check(kFaceWireFieldCount == 4 + 1 + 1 + 70 + 2,
          "wire field count is 78 by the documented arithmetic");

    // No session attaches on this VM (no runtime), so the tracker
    // has no session to run against.
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());

    const FaceCreateResult create = create_xr_face_tracker();
    std::printf("create kind=%d reason='%s' has_xr_result=%d xr_result=%d\n",
                static_cast<int>(create.kind), create.reason.c_str(),
                static_cast<int>(create.has_xr_result), create.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(create.kind == FaceKind::kError,
          "real build: create without an attached session is an Error");
    check(!create.reason.empty(), "real build: reason is non-empty");
    check(!create.has_xr_result || create.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
    check(!create.face_created,
          "real build: a failed create sets up no tracker");
    // The attach never got far enough to report capture facts.
    const XrCaptureFacts facts = xr_session_capture_facts();
    check(!facts.known && !facts.face_tracking_enabled,
          "real build: capture facts are unknown without an attach");
#else
    check(create.kind == FaceKind::kLoaderMissing,
          "stub create is LoaderMissing");
    check(!create.has_xr_result,
          "stub create invents no XrResult code");
    check(std::strcmp(create.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no face tracking on "
                      "this build") == 0,
          "stub create reason matches the seam contract");
    check(!create.face_created, "stub create sets up no tracker");
#endif

    check(!xr_face_tracker_created(),
          "face_tracker_created() is false after a failed create");

    // Sample without a created tracker is an error / loader-missing
    // — never a crash, never a fake face.
    const FaceSampleResult sample = sample_xr_face(12345);
    std::printf("sample kind=%d reason='%s'\n",
                static_cast<int>(sample.kind), sample.reason.c_str());
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(sample.kind == FaceKind::kError && !sample.reason.empty(),
          "real build: sample without a created tracker is an error with a reason");
#else
    check(sample.kind == FaceKind::kLoaderMissing,
          "stub sample is LoaderMissing");
    check(!sample.has_xr_result, "stub sample invents no XrResult code");
#endif
    check(sample.timestamp_ns == 0, "a failed sample carries no timestamp");
    check(!sample.valid, "a failed sample is not valid");
    bool weights_zero = true;
    for (int i = 0; i < kFaceWeightCount; ++i) {
        if (sample.weights[i] != 0.0f) weights_zero = false;
    }
    check(weights_zero, "a failed sample carries zero weights");

    // Destroy without a created tracker succeeds — nothing to destroy.
    const FaceCallResult destroy = destroy_xr_face_tracker();
    check(destroy.kind == FaceKind::kOk,
          "destroy without a tracker succeeds");
    check(!xr_face_tracker_created(), "face_tracker_created() is false after destroy");

    // A second create after a failed first one runs again (no stuck
    // state from the failure) and answers the same way.
    const FaceCreateResult create2 = create_xr_face_tracker();
    check(create2.kind == create.kind,
          "re-create after failure answers the same kind");
    check(!xr_face_tracker_created(),
          "face_tracker_created() is false after re-create failure");
    const FaceCallResult destroy2 = destroy_xr_face_tracker();
    check(destroy2.kind == FaceKind::kOk,
          "destroy after re-create failure succeeds");

    std::printf("xr_face_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
