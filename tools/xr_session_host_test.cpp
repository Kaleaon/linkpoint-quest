// xr_session_host_test.cpp — host verification for the native OpenXR
// session attach.
//
// Runs on the Linux development VM, where there is no XR runtime and
// no headset. It is compiled twice by hidden_files/verify.sh:
//
//  * stub build (no LINKPOINT_QUEST_HAVE_OPENXR): the shipped stub
//    must answer honestly — attach is LoaderMissing with the exact
//    seam reason and no invented codes, begin/end are errors,
//    detach succeeds (nothing was ever attached), attached() is false.
//  * real build (-DLINKPOINT_QUEST_HAVE_OPENXR, linked against the
//    stock OpenXR loader shipped with Blender on this VM, plus the
//    system Vulkan loader): the real attach must run without
//    crashing and answer honestly — not Attached (there is no runtime
//    here), a non-empty reason, and a real non-zero XrResult code
//    when one ran; begin/end without an attach are errors, detach
//    without an attach succeeds, attached() stays false.
//
// This proves the attach logic and its error mapping; it does not
// prove the attach works on a Quest (UNVERIFIED-ON-DEVICE).
#include <cstdio>
#include <cstring>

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
    const AttachResult a = attach_xr_session();

    std::printf("attach kind=%d runtime='%s' system='%s' reason='%s' "
                "has_xr_result=%d xr_result=%d has_vk_result=%d vk_result=%d\n",
                static_cast<int>(a.kind), a.runtime_name.c_str(),
                a.system_name.c_str(), a.reason.c_str(),
                static_cast<int>(a.has_xr_result), a.xr_result,
                static_cast<int>(a.has_vk_result), a.vk_result);

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    check(a.kind != AttachKind::kAttached,
          "real build: no runtime here, never Attached");
    check(!a.reason.empty(), "real build: reason is non-empty");
    check(!a.has_xr_result || a.xr_result != 0,
          "real build: a carried XrResult is a real non-zero code");
    check(!a.has_vk_result || a.vk_result != 0,
          "real build: a carried VkResult is a real non-zero code");
    check(a.kind == AttachKind::kAbsent || a.kind == AttachKind::kError,
          "real build: kind is Absent or Error");
    check(a.runtime_name.empty() && a.system_name.empty(),
          "real build: a failed attach names no runtime or system");
#else
    check(a.kind == AttachKind::kLoaderMissing, "stub attach is LoaderMissing");
    check(!a.has_xr_result && !a.has_vk_result,
          "stub attach invents no XrResult or VkResult code");
    check(std::strcmp(a.reason.c_str(),
                      "Native OpenXR loader library (quest_xr) was built "
                      "without the OpenXR SDK — no session attach on this "
                      "build") == 0,
          "stub attach reason matches the seam contract");
    check(a.runtime_name.empty() && a.system_name.empty(),
          "stub attach names no runtime or system");
#endif

    check(!xr_session_attached(), "attached() is false after a failed attach");

    // M3 capture seams: the extension-selection rule is pure, so
    // it is unit-checked in both builds. Only the extensions the
    // runtime enumerated are enabled, in the pinned order (eye
    // gaze, hand, body, face); duplicates in the input never double an
    // entry; an empty enumeration enables nothing.
    check(select_capture_extensions({}) == std::vector<std::string>{},
          "capture selection: empty enumeration enables nothing");
    check(select_capture_extensions({
                "XR_KHR_vulkan_enable2",
                "XR_EXT_hand_tracking",
            }) == std::vector<std::string>{"XR_EXT_hand_tracking"},
          "capture selection: only the enumerated hand extension");
    check(select_capture_extensions({
                "XR_FB_body_tracking",
                "XR_EXT_eye_gaze_interaction",
                "XR_EXT_hand_tracking",
            }) == std::vector<std::string>{
                "XR_EXT_eye_gaze_interaction",
                "XR_EXT_hand_tracking",
                "XR_FB_body_tracking",
            },
          "capture selection: all three, in pinned order regardless of input order");
    check(select_capture_extensions({
                "XR_FB_face_tracking2",
                "XR_FB_body_tracking",
                "XR_EXT_eye_gaze_interaction",
                "XR_EXT_hand_tracking",
            }) == std::vector<std::string>{
                "XR_EXT_eye_gaze_interaction",
                "XR_EXT_hand_tracking",
                "XR_FB_body_tracking",
                "XR_FB_face_tracking2",
            },
          "capture selection: all four, face tracking last in pinned order");
    check(select_capture_extensions({
                "XR_FB_face_tracking2",
            }) == std::vector<std::string>{"XR_FB_face_tracking2"},
          "capture selection: only the enumerated face extension");
    check(select_capture_extensions({
                "XR_FB_face_tracking",
            }) == std::vector<std::string>{},
          "capture selection: the v1 face extension is not enabled — v2 only");
    check(select_capture_extensions({
                "XR_EXT_hand_tracking",
                "XR_EXT_hand_tracking",
                "XR_FB_body_tracking",
            }) == std::vector<std::string>{
                "XR_EXT_hand_tracking",
                "XR_FB_body_tracking",
            },
          "capture selection: duplicates collapse to one entry each");
    check(select_capture_extensions({
                "XR_EXT_eye_gaze_interaction",
                "XR_SOME_OTHER_EXTENSION",
            }) == std::vector<std::string>{"XR_EXT_eye_gaze_interaction"},
          "capture selection: unknown extensions are ignored");

    // A failed attach reports no capture facts — the flags are
    // unreported, never false-by-default. (The enablement +
    // system-properties query only run on a live runtime, so no
    // host build can exercise them; the selection rule above is
    // what this VM can prove. UNVERIFIED-ON-DEVICE.)
    check(!a.capture_known, "failed attach reports no capture facts");
    check(!a.eye_gaze_enabled && !a.hand_tracking_enabled &&
              !a.body_tracking_enabled && !a.face_tracking_enabled,
          "failed attach enables no capture extension");
    check(!a.eye_gaze_supported && !a.hand_tracking_supported &&
              !a.body_tracking_supported && !a.face_tracking_supported,
          "failed attach supports no capture source");

    // begin / end without an attach are errors, never a crash.
    const SessionCallResult begin = begin_xr_session();
    check(begin.kind == AttachKind::kError && !begin.reason.empty(),
          "begin without attach is an error with a reason");
    const SessionCallResult end = end_xr_session();
    check(end.kind == AttachKind::kError && !end.reason.empty(),
          "end without attach is an error with a reason");

    // detach without an attach succeeds — nothing to destroy.
    const SessionCallResult detach = detach_xr_session();
    check(detach.kind == AttachKind::kAttached,
          "detach without attach succeeds");
    check(!xr_session_attached(), "attached() is false after detach");

    // A second attach after a failed first one runs again (no stuck
    // state from the failure) and answers the same way.
    const AttachResult a2 = attach_xr_session();
    check(a2.kind == a.kind, "re-attach after failure answers the same kind");
    check(!xr_session_attached(), "attached() is false after re-attach failure");
    const SessionCallResult detach2 = detach_xr_session();
    check(detach2.kind == AttachKind::kAttached,
          "detach after re-attach failure succeeds");

    std::printf("xr_session_host_test: %d checks, %d failures\n", g_checks,
                g_failures);
    return g_failures == 0 ? 0 : 1;
}
