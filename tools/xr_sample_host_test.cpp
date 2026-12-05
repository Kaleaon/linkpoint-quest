// xr_sample_host_test.cpp — host verification for the native
// per-frame capture sampling.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — create / sample are LoaderMissing with
//    the exact seam reason and no invented codes, destroy succeeds
//    (nothing was ever created), xr_capture_created() is false.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the attach fails first (no runtime
//    here), so the real create must answer honestly — not Ok, a
//    non-empty reason, and a real non-zero XrResult code when one
//    ran; sample without a created capture is an error, destroy
//    without a created capture succeeds, xr_capture_created()
//    stays false, and the attach's capture facts read unknown.
//
// This proves the sampler logic and its error mapping; it does not
// prove sampling works on a Quest (UNVERIFIED-ON-DEVICE) — the live
// path (action sets, hand trackers, body tracker against a running
// session) is a first-run-on-hardware item.
#include <cstdio>
#include <cstring>

#include "xr_sample.h"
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
    check(kSampleHandJointCount == 26,
          "hand joint count is the spec's 26");
    check(kSampleBodyJointCount == 13,
          "body joint count is the 13 the wire carries");
    check(kSampleBodyJointFbIndices[0] == 1 &&
              kSampleBodyJointFbIndices[1] == 3 &&
              kSampleBodyJointFbIndices[2] == 5 &&
              kSampleBodyJointFbIndices[3] == 6 &&
              kSampleBodyJointFbIndices[4] == 7 &&
              kSampleBodyJointFbIndices[5] == 9 &&
              kSampleBodyJointFbIndices[6] == 14 &&
              kSampleBodyJointFbIndices[7] == 8 &&
              kSampleBodyJointFbIndices[8] == 13 &&
              kSampleBodyJointFbIndices[9] == 11 &&
              kSampleBodyJointFbIndices[10] == 16 &&
              kSampleBodyJointFbIndices[11] == 19 &&
              kSampleBodyJointFbIndices[12] == 45,
          "body joint table is the FB enum in JointId order");
    check(kSampleWireFieldCount ==
              4 + 8 + 2 * 18 + 2 * (1 + 26 * 4 + 4) + (1 + 13 * 8) + 6,
          "wire field count is 377 by the documented arithmetic");

    // No session attaches on this VM (no runtime), so the sampler
    // has no session to run against.
    const AttachResult attach = attach_xr_session();
    std::printf("attach kind=%d reason='%s'\n",
                static_cast<int>(attach.kind), attach.reason.c_str());

    const SampleCreateResult create = create_xr_capture();
    std::printf("create kind=%d reason='%s' has_xr_result=%d xr_result=%d\n",
                static_cast<int>(create.kind), create.reason.c_str(),
                static_cast<int>(create.has_xr_result), create.xr_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(attach.kind != AttachKind::kAttached,
          "real build: no runtime here, attach never Attached");
    check(create.kind == SampleKind::kError,
          "real build: create without an attached session is an Error");
    check(!create.reason.empty(), "real build: reason is non-empty");
    check(!create.has_xr_result || create.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
    check(!create.eye_created && !create.hand_created &&
              !create.body_created && !create.controllers_created,
          "real build: a failed create sets up no source");
    // The attach never got far enough to report capture facts.
    const XrCaptureFacts facts = xr_session_capture_facts();
    check(!facts.known && !facts.eye_gaze_enabled &&
              !facts.hand_tracking_enabled && !facts.body_tracking_enabled,
          "real build: capture facts are unknown without an attach");
#else
    check(create.kind == SampleKind::kLoaderMissing,
          "stub create is LoaderMissing");
    check(!create.has_xr_result,
          "stub create invents no XrResult code");
    check(std::strcmp(create.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no capture sampling on "
                      "this build") == 0,
          "stub create reason matches the seam contract");
    check(!create.eye_created && !create.hand_created &&
              !create.body_created && !create.controllers_created,
          "stub create sets up no source");
#endif

    check(!xr_capture_created(),
          "capture_created() is false after a failed create");

    // Sample without a created capture is an error / loader-missing
    // — never a crash, never a fake sample. The eye flag changes
    // nothing on this path (there is no capture to skip the gaze
    // in); the skip itself is only observable on a live session,
    // which the Kotlin harness checks through the fake bridge
    // (docs/M5-EYE-GAZE-SKIP.md) — here both flags must answer
    // the same way.
    const SampleResult sample = sample_xr_capture(12345, true);
    const SampleResult sample_no_eye = sample_xr_capture(12345, false);
    std::printf("sample kind=%d reason='%s'\n",
                static_cast<int>(sample.kind), sample.reason.c_str());
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(sample.kind == SampleKind::kError && !sample.reason.empty(),
          "real build: sample without a created capture is an error with a reason");
    check(sample_no_eye.kind == SampleKind::kError,
          "real build: sample with the eye skipped answers the same error");
#else
    check(sample.kind == SampleKind::kLoaderMissing,
          "stub sample is LoaderMissing");
    check(!sample.has_xr_result, "stub sample invents no XrResult code");
    check(sample_no_eye.kind == SampleKind::kLoaderMissing,
          "stub sample with the eye skipped is LoaderMissing too");
#endif
    check(sample.timestamp_ns == 0, "a failed sample carries no timestamp");
    check(!sample.gaze.valid && !sample.left_hand.valid &&
              !sample.right_hand.valid && !sample.body_valid,
          "a failed sample reports every source invalid");

    // Destroy without a created capture succeeds — nothing to destroy.
    const SampleCallResult destroy = destroy_xr_capture();
    check(destroy.kind == SampleKind::kOk,
          "destroy without a capture succeeds");
    check(!xr_capture_created(), "capture_created() is false after destroy");

    // A second create after a failed first one runs again (no stuck
    // state from the failure) and answers the same way.
    const SampleCreateResult create2 = create_xr_capture();
    check(create2.kind == create.kind,
          "re-create after failure answers the same kind");
    check(!xr_capture_created(),
          "capture_created() is false after re-create failure");
    const SampleCallResult destroy2 = destroy_xr_capture();
    check(destroy2.kind == SampleKind::kOk,
          "destroy after re-create failure succeeds");

    std::printf("xr_sample_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
