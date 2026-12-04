// xr_sample.cpp — native per-frame capture sampling for linkpoint-quest.
//
// M3 step (docs/M3-SAMPLING.md): action sets for the eye-gaze pose
// and the Touch controllers, hand trackers for the 26-joint hands,
// the Meta body tracker for the body skeleton — sampled once per
// frame at the frame loop's predicted display time, in the
// sampler's own LOCAL reference space.
//
// The create is best-effort per source (a source the attach did
// not enable is never attempted; a source whose setup fails is
// recorded and sampled as invalid, never a failed create). The
// sample never fails a frame for one bad source: only a failed
// xrSyncActions fails the sample; a failed locate invalidates
// that source for the frame and keeps the rest.
#include "xr_sample.h"

#include <cstring>
#include <vector>

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
#include <openxr/openxr.h>

#include "xr_session.h"
#endif

namespace lpquest {

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// --- result helpers (same shape as the frame module's) ----------
SampleCallResult call_error(const std::string& reason) {
    SampleCallResult out;
    out.kind = SampleKind::kError;
    out.reason = reason;
    return out;
}

SampleCallResult call_xr_error(const std::string& reason, XrResult rc) {
    SampleCallResult out;
    out.kind = SampleKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

SampleCreateResult create_error(const std::string& reason) {
    SampleCreateResult out;
    out.kind = SampleKind::kError;
    out.reason = reason;
    return out;
}

SampleCreateResult create_xr_error(const std::string& reason, XrResult rc) {
    SampleCreateResult out;
    out.kind = SampleKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

SampleResult sample_error(const std::string& reason) {
    SampleResult out;
    out.kind = SampleKind::kError;
    out.reason = reason;
    return out;
}

SampleResult sample_xr_error(const std::string& reason, XrResult rc) {
    SampleResult out;
    out.kind = SampleKind::kError;
    out.reason = reason;
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

XrPosef identity_pose() {
    XrPosef pose{};
    pose.orientation.x = 0.0f;
    pose.orientation.y = 0.0f;
    pose.orientation.z = 0.0f;
    pose.orientation.w = 1.0f;
    pose.position.x = 0.0f;
    pose.position.y = 0.0f;
    pose.position.z = 0.0f;
    return pose;
}

// The body-joint table (xr_sample.h) against the SDK enum — a
// header change that renumbered a joint fails this compile, not
// the device.
static_assert(kSampleBodyJointFbIndices[0] == XR_BODY_JOINT_HIPS_FB, "pelvis");
static_assert(kSampleBodyJointFbIndices[1] == XR_BODY_JOINT_SPINE_MIDDLE_FB, "torso");
static_assert(kSampleBodyJointFbIndices[2] == XR_BODY_JOINT_CHEST_FB, "chest");
static_assert(kSampleBodyJointFbIndices[3] == XR_BODY_JOINT_NECK_FB, "neck");
static_assert(kSampleBodyJointFbIndices[4] == XR_BODY_JOINT_HEAD_FB, "head");
static_assert(kSampleBodyJointFbIndices[5] == XR_BODY_JOINT_LEFT_SCAPULA_FB, "collar L");
static_assert(kSampleBodyJointFbIndices[6] == XR_BODY_JOINT_RIGHT_SCAPULA_FB, "collar R");
static_assert(kSampleBodyJointFbIndices[7] == XR_BODY_JOINT_LEFT_SHOULDER_FB, "shoulder L");
static_assert(kSampleBodyJointFbIndices[8] == XR_BODY_JOINT_RIGHT_SHOULDER_FB, "shoulder R");
static_assert(kSampleBodyJointFbIndices[9] == XR_BODY_JOINT_LEFT_ARM_LOWER_FB, "elbow L");
static_assert(kSampleBodyJointFbIndices[10] == XR_BODY_JOINT_RIGHT_ARM_LOWER_FB, "elbow R");
static_assert(kSampleBodyJointFbIndices[11] == XR_BODY_JOINT_LEFT_HAND_WRIST_FB, "wrist L");
static_assert(kSampleBodyJointFbIndices[12] == XR_BODY_JOINT_RIGHT_HAND_WRIST_FB, "wrist R");

// Loads an extension entry point through xrGetInstanceProcAddr.
// Extension functions are not loader exports — the pointer is the
// only way in — so a missing pointer means that source cannot be
// set up, never a link error.
template <typename T>
bool load_proc(XrInstance instance, const char* name, T* out) {
    PFN_xrVoidFunction fn = nullptr;
    if (XR_FAILED(xrGetInstanceProcAddr(instance, name, &fn)) || fn == nullptr) {
        return false;
    }
    *out = reinterpret_cast<T>(fn);
    return true;
}

void fill_pose(SamplePose* out, const XrPosef& pose, XrSpaceLocationFlags flags) {
    out->position[0] = pose.position.x;
    out->position[1] = pose.position.y;
    out->position[2] = pose.position.z;
    out->orientation[0] = pose.orientation.x;
    out->orientation[1] = pose.orientation.y;
    out->orientation[2] = pose.orientation.z;
    out->orientation[3] = pose.orientation.w;
    out->valid = (flags & XR_SPACE_LOCATION_POSITION_VALID_BIT) != 0 &&
                 (flags & XR_SPACE_LOCATION_ORIENTATION_VALID_BIT) != 0;
}

// The one capture. All handles start null; cleanup destroys in
// reverse creation order, guarded per handle.
struct SampleState {
    bool created = false;
    XrSpace local_space = XR_NULL_HANDLE;
    XrActionSet action_set = XR_NULL_HANDLE;
    XrPath gaze_subaction = XR_NULL_PATH;
    XrAction gaze_action = XR_NULL_HANDLE;
    XrSpace gaze_space = XR_NULL_HANDLE;
    bool gaze_created = false;
    // Controllers: one grip / aim action each with a per-hand
    // subaction, one trigger + one grip float action each.
    XrAction grip_action = XR_NULL_HANDLE;
    XrAction aim_action = XR_NULL_HANDLE;
    XrAction trigger_action = XR_NULL_HANDLE;
    XrAction grip_value_action = XR_NULL_HANDLE;
    XrSpace grip_space[2] = {XR_NULL_HANDLE, XR_NULL_HANDLE};
    XrSpace aim_space[2] = {XR_NULL_HANDLE, XR_NULL_HANDLE};
    XrPath hand_subaction[2] = {XR_NULL_PATH, XR_NULL_PATH};
    bool controllers_created = false;
    // Hand trackers: [0] left, [1] right.
    PFN_xrCreateHandTrackerEXT create_hand_tracker = nullptr;
    PFN_xrDestroyHandTrackerEXT destroy_hand_tracker = nullptr;
    PFN_xrLocateHandJointsEXT locate_hand_joints = nullptr;
    XrHandTrackerEXT hand_tracker[2] = {XR_NULL_HANDLE, XR_NULL_HANDLE};
    bool hand_created = false;
    // Body tracker (the full 70-joint set, DEFAULT first).
    PFN_xrCreateBodyTrackerFB create_body_tracker = nullptr;
    PFN_xrDestroyBodyTrackerFB destroy_body_tracker = nullptr;
    PFN_xrLocateBodyJointsFB locate_body_joints = nullptr;
    XrBodyTrackerFB body_tracker = XR_NULL_HANDLE;
    bool body_created = false;
    std::string body_joint_set;
};

SampleState g_sample;

// Destroys everything create() built, in reverse order, guarded
// per handle. Safe to call on a half-built state (a failed
// create) and on an empty one. Action spaces go before the action
// set that owns their actions; the LOCAL space goes last.
void cleanup_sample() {
    if (g_sample.body_tracker != XR_NULL_HANDLE &&
        g_sample.destroy_body_tracker != nullptr) {
        g_sample.destroy_body_tracker(g_sample.body_tracker);
        g_sample.body_tracker = XR_NULL_HANDLE;
    }
    for (int i = 0; i < 2; ++i) {
        if (g_sample.hand_tracker[i] != XR_NULL_HANDLE &&
            g_sample.destroy_hand_tracker != nullptr) {
            g_sample.destroy_hand_tracker(g_sample.hand_tracker[i]);
            g_sample.hand_tracker[i] = XR_NULL_HANDLE;
        }
    }
    for (int i = 0; i < 2; ++i) {
        if (g_sample.grip_space[i] != XR_NULL_HANDLE) {
            xrDestroySpace(g_sample.grip_space[i]);
            g_sample.grip_space[i] = XR_NULL_HANDLE;
        }
        if (g_sample.aim_space[i] != XR_NULL_HANDLE) {
            xrDestroySpace(g_sample.aim_space[i]);
            g_sample.aim_space[i] = XR_NULL_HANDLE;
        }
    }
    if (g_sample.gaze_space != XR_NULL_HANDLE) {
        xrDestroySpace(g_sample.gaze_space);
        g_sample.gaze_space = XR_NULL_HANDLE;
    }
    if (g_sample.action_set != XR_NULL_HANDLE) {
        // Destroying the set destroys its actions with it.
        xrDestroyActionSet(g_sample.action_set);
        g_sample.action_set = XR_NULL_HANDLE;
    }
    g_sample.gaze_action = XR_NULL_HANDLE;
    g_sample.grip_action = XR_NULL_HANDLE;
    g_sample.aim_action = XR_NULL_HANDLE;
    g_sample.trigger_action = XR_NULL_HANDLE;
    g_sample.grip_value_action = XR_NULL_HANDLE;
    if (g_sample.local_space != XR_NULL_HANDLE) {
        xrDestroySpace(g_sample.local_space);
        g_sample.local_space = XR_NULL_HANDLE;
    }
    g_sample.created = false;
    g_sample.gaze_created = false;
    g_sample.controllers_created = false;
    g_sample.hand_created = false;
    g_sample.body_created = false;
    g_sample.body_joint_set.clear();
}

// One action-space locate: the action's pose state, then the space
// at the display time. An inactive action is a pose the runtime
// never offered (valid false); a failed locate is the same —
// never a throw, never a stale pose. The session is the first
// argument of xrGetActionStatePose (OpenXR 1.1) — the action alone
// does not identify it.
void locate_action_pose(XrSession session, XrAction action, XrPath subaction,
                        XrSpace space, XrSpace base_space, XrTime time,
                        SamplePose* out) {
    *out = SamplePose{};
    XrActionStateGetInfo get_info{XR_TYPE_ACTION_STATE_GET_INFO};
    get_info.action = action;
    get_info.subactionPath = subaction;
    XrActionStatePose state{XR_TYPE_ACTION_STATE_POSE};
    if (XR_FAILED(xrGetActionStatePose(session, &get_info, &state)) ||
        state.isActive == XR_FALSE) {
        return;
    }
    XrSpaceLocation location{XR_TYPE_SPACE_LOCATION};
    if (XR_FAILED(xrLocateSpace(space, base_space, time, &location))) {
        return;
    }
    fill_pose(out, location.pose, location.locationFlags);
}

float action_float(XrSession session, XrAction action, XrPath subaction) {
    XrActionStateGetInfo get_info{XR_TYPE_ACTION_STATE_GET_INFO};
    get_info.action = action;
    get_info.subactionPath = subaction;
    XrActionStateFloat state{XR_TYPE_ACTION_STATE_FLOAT};
    if (XR_FAILED(xrGetActionStateFloat(session, &get_info, &state)) ||
        state.isActive == XR_FALSE) {
        return 0.0f;
    }
    return state.currentState;
}

}  // namespace

SampleCreateResult create_xr_capture() {
    if (g_sample.created) {
        return create_error("Capture is already created");
    }
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return create_error("No OpenXR session attached — attach first");
    }
    const XrCaptureFacts facts = xr_session_capture_facts();

    SampleCreateResult out;
    out.kind = SampleKind::kOk;
    out.eye_enabled = facts.eye_gaze_enabled;
    out.hand_enabled = facts.hand_tracking_enabled;
    out.body_enabled = facts.body_tracking_enabled;
    // Controllers have no extension to gate on: the Touch profile
    // suggestion is attempted whenever a session is attached, and
    // its failure is what reports them absent.
    out.controllers_enabled = true;

    std::vector<std::string> problems;

    // The sampler's own LOCAL space: every locate below runs
    // against it (never the frame module's — the sampler must keep
    // working if the frame spaces are recreated).
    const XrPosef identity = identity_pose();
    XrReferenceSpaceCreateInfo local_info{
        XR_TYPE_REFERENCE_SPACE_CREATE_INFO};
    local_info.referenceSpaceType = XR_REFERENCE_SPACE_TYPE_LOCAL;
    local_info.poseInReferenceSpace = identity;
    XrSpace local_space = XR_NULL_HANDLE;
    XrResult rc = xrCreateReferenceSpace(handles.session, &local_info, &local_space);
    if (XR_FAILED(rc)) {
        return create_xr_error("xrCreateReferenceSpace (LOCAL) failed", rc);
    }
    g_sample.local_space = local_space;

    // The action set is always created: gaze when its extension
    // is enabled, controllers always (the profile suggestion
    // decides whether they live).
    {
        XrActionSetCreateInfo set_info{XR_TYPE_ACTION_SET_CREATE_INFO};
        std::strncpy(set_info.actionSetName, "linkpoint_capture",
                     sizeof(set_info.actionSetName) - 1);
        std::strncpy(set_info.localizedActionSetName, "Linkpoint capture",
                     sizeof(set_info.localizedActionSetName) - 1);
        set_info.priority = 0;
        XrActionSet action_set = XR_NULL_HANDLE;
        rc = xrCreateActionSet(handles.instance, &set_info, &action_set);
        if (XR_FAILED(rc)) {
            SampleCreateResult failed =
                create_xr_error("xrCreateActionSet failed", rc);
            cleanup_sample();
            return failed;
        }
        g_sample.action_set = action_set;

        XrPath hand_subaction[2] = {XR_NULL_PATH, XR_NULL_PATH};
        const char* hand_paths[2] = {"/user/hand/left", "/user/hand/right"};
        for (int i = 0; i < 2; ++i) {
            if (XR_FAILED(xrStringToPath(handles.instance, hand_paths[i],
                                         &hand_subaction[i]))) {
                hand_subaction[i] = XR_NULL_PATH;
            }
            g_sample.hand_subaction[i] = hand_subaction[i];
        }

        auto make_action = [&](const char* name, const char* localized,
                               XrActionType type, XrPath subaction,
                               XrAction* created) -> bool {
            XrActionCreateInfo info{XR_TYPE_ACTION_CREATE_INFO};
            std::strncpy(info.actionName, name, sizeof(info.actionName) - 1);
            std::strncpy(info.localizedActionName, localized,
                         sizeof(info.localizedActionName) - 1);
            info.actionType = type;
            info.countSubactionPaths = subaction == XR_NULL_PATH ? 0 : 1;
            info.subactionPaths = subaction == XR_NULL_PATH ? nullptr : &subaction;
            return XR_SUCCEEDED(xrCreateAction(action_set, &info, created));
        };
        auto make_space = [&](XrAction action, XrPath subaction,
                              XrSpace* created) -> bool {
            XrActionSpaceCreateInfo info{XR_TYPE_ACTION_SPACE_CREATE_INFO};
            info.action = action;
            info.subactionPath = subaction;
            info.poseInActionSpace = identity;
            return XR_SUCCEEDED(
                xrCreateActionSpace(handles.session, &info, created));
        };

        // Eye gaze: one pose action on the eye-gaze subaction path.
        if (facts.eye_gaze_enabled) {
            XrPath gaze_path = XR_NULL_PATH;
            if (XR_FAILED(xrStringToPath(
                    handles.instance, "/user/eyes_ext/input/gaze_ext/pose",
                    &gaze_path))) {
                problems.push_back("eye gaze subaction path is unknown to the runtime");
            } else {
                g_sample.gaze_subaction = gaze_path;
                XrAction gaze = XR_NULL_HANDLE;
                if (!make_action("gaze_pose", "Eye gaze pose",
                                 XR_ACTION_TYPE_POSE_INPUT, gaze_path, &gaze)) {
                    problems.push_back("eye gaze action creation failed");
                } else {
                    g_sample.gaze_action = gaze;
                    XrSpace space = XR_NULL_HANDLE;
                    if (!make_space(gaze, gaze_path, &space)) {
                        problems.push_back("eye gaze action space creation failed");
                    } else {
                        g_sample.gaze_space = space;
                        g_sample.gaze_created = true;
                    }
                }
            }
        }

        // Controllers: grip + aim pose actions and trigger + grip
        // float actions, one subaction per hand.
        XrAction grip = XR_NULL_HANDLE;
        XrAction aim = XR_NULL_HANDLE;
        XrAction trigger = XR_NULL_HANDLE;
        XrAction grip_value = XR_NULL_HANDLE;
        // One action per input, both hand subactions on each: a
        // single grip action serves the left and right grip poses
        // (the subaction path picks the hand at locate / state
        // time), and likewise for aim / trigger / grip.
        {
            XrActionCreateInfo info{XR_TYPE_ACTION_CREATE_INFO};
            auto make_dual = [&](const char* name, const char* localized,
                                 XrActionType type, XrAction* created) -> bool {
                std::strncpy(info.actionName, name, sizeof(info.actionName) - 1);
                std::strncpy(info.localizedActionName, localized,
                             sizeof(info.localizedActionName) - 1);
                info.actionType = type;
                info.countSubactionPaths = 2;
                info.subactionPaths = hand_subaction;
                return XR_SUCCEEDED(xrCreateAction(action_set, &info, created));
            };
            const bool grip_ok = make_dual("grip_pose", "Controller grip pose",
                                           XR_ACTION_TYPE_POSE_INPUT, &grip);
            const bool aim_ok = make_dual("aim_pose", "Controller aim pose",
                                          XR_ACTION_TYPE_POSE_INPUT, &aim);
            const bool trigger_ok = make_dual("trigger_value", "Trigger value",
                                              XR_ACTION_TYPE_FLOAT_INPUT, &trigger);
            const bool grip_value_ok = make_dual(
                "grip_value", "Grip value", XR_ACTION_TYPE_FLOAT_INPUT, &grip_value);
            if (!grip_ok || !aim_ok || !trigger_ok || !grip_value_ok) {
                problems.push_back("controller action creation failed");
            } else {
                g_sample.grip_action = grip;
                g_sample.aim_action = aim;
                g_sample.trigger_action = trigger;
                g_sample.grip_value_action = grip_value;
                bool spaces_ok = true;
                for (int i = 0; i < 2; ++i) {
                    XrSpace grip_space = XR_NULL_HANDLE;
                    XrSpace aim_space = XR_NULL_HANDLE;
                    if (!make_space(grip, hand_subaction[i], &grip_space) ||
                        !make_space(aim, hand_subaction[i], &aim_space)) {
                        spaces_ok = false;
                        break;
                    }
                    g_sample.grip_space[i] = grip_space;
                    g_sample.aim_space[i] = aim_space;
                }
                if (!spaces_ok) {
                    problems.push_back("controller action space creation failed");
                } else {
                    // Suggest the Touch interaction profile: the
                    // bindings that make the actions live on a
                    // Quest. A runtime that does not know the
                    // profile answers an error — controllers stay
                    // uncreated, never a failed create.
                    XrPath profile = XR_NULL_PATH;
                    XrPath bindings_path[8] = {};
                    const char* binding_names[8] = {
                        "/user/hand/left/input/grip/pose",
                        "/user/hand/right/input/grip/pose",
                        "/user/hand/left/input/aim/pose",
                        "/user/hand/right/input/aim/pose",
                        "/user/hand/left/input/trigger/value",
                        "/user/hand/right/input/trigger/value",
                        "/user/hand/left/input/squeeze/value",
                        "/user/hand/right/input/squeeze/value",
                    };
                    XrAction binding_actions[8] = {grip, grip, aim, aim,
                                                   trigger, trigger,
                                                   grip_value, grip_value};
                    bool paths_ok = XR_SUCCEEDED(xrStringToPath(
                        handles.instance,
                        "/interaction_profiles/oculus/touch_controller", &profile));
                    for (int i = 0; i < 8 && paths_ok; ++i) {
                        paths_ok = XR_SUCCEEDED(xrStringToPath(
                            handles.instance, binding_names[i], &bindings_path[i]));
                    }
                    bool suggested = false;
                    if (paths_ok) {
                        XrActionSuggestedBinding suggested_bindings[8];
                        for (int i = 0; i < 8; ++i) {
                            suggested_bindings[i].action = binding_actions[i];
                            suggested_bindings[i].binding = bindings_path[i];
                        }
                        XrInteractionProfileSuggestedBinding suggest{
                            XR_TYPE_INTERACTION_PROFILE_SUGGESTED_BINDING};
                        suggest.interactionProfile = profile;
                        suggest.countSuggestedBindings = 8;
                        suggest.suggestedBindings = suggested_bindings;
                        suggested = XR_SUCCEEDED(
                            xrSuggestInteractionProfileBindings(
                                handles.instance, &suggest));
                    }
                    if (!suggested) {
                        problems.push_back(
                            "Touch interaction profile suggestion failed — "
                            "controllers unavailable on this runtime");
                    } else {
                        XrSessionActionSetsAttachInfo attach_info{
                            XR_TYPE_SESSION_ACTION_SETS_ATTACH_INFO};
                        attach_info.countActionSets = 1;
                        attach_info.actionSets = &action_set;
                        if (XR_FAILED(xrAttachSessionActionSets(
                                handles.session, &attach_info))) {
                            problems.push_back(
                                "attaching the capture action set failed");
                        } else {
                            g_sample.controllers_created = true;
                        }
                    }
                }
            }
        }
    }

    // Hand trackers (extension entry points, not loader exports).
    if (facts.hand_tracking_enabled) {
        const bool procs =
            load_proc(handles.instance, "xrCreateHandTrackerEXT",
                      &g_sample.create_hand_tracker) &&
            load_proc(handles.instance, "xrDestroyHandTrackerEXT",
                      &g_sample.destroy_hand_tracker) &&
            load_proc(handles.instance, "xrLocateHandJointsEXT",
                      &g_sample.locate_hand_joints);
        if (!procs) {
            problems.push_back("hand tracking entry points are missing");
        } else {
            bool trackers_ok = true;
            const XrHandEXT hands[2] = {XR_HAND_LEFT_EXT, XR_HAND_RIGHT_EXT};
            for (int i = 0; i < 2; ++i) {
                XrHandTrackerCreateInfoEXT info{
                    XR_TYPE_HAND_TRACKER_CREATE_INFO_EXT};
                info.hand = hands[i];
                info.handJointSet = XR_HAND_JOINT_SET_DEFAULT_EXT;
                XrHandTrackerEXT tracker = XR_NULL_HANDLE;
                if (XR_FAILED(g_sample.create_hand_tracker(
                        handles.session, &info, &tracker))) {
                    trackers_ok = false;
                    break;
                }
                g_sample.hand_tracker[i] = tracker;
            }
            if (!trackers_ok) {
                problems.push_back("hand tracker creation failed");
            } else {
                g_sample.hand_created = true;
            }
        }
    }

    // Body tracker (extension entry points, not loader exports).
    // DEFAULT joint set first (the 70-joint set); FULL_BODY_META
    // if the runtime only offers that one.
    if (facts.body_tracking_enabled) {
        const bool procs =
            load_proc(handles.instance, "xrCreateBodyTrackerFB",
                      &g_sample.create_body_tracker) &&
            load_proc(handles.instance, "xrDestroyBodyTrackerFB",
                      &g_sample.destroy_body_tracker) &&
            load_proc(handles.instance, "xrLocateBodyJointsFB",
                      &g_sample.locate_body_joints);
        if (!procs) {
            problems.push_back("body tracking entry points are missing");
        } else {
            XrBodyTrackerFB tracker = XR_NULL_HANDLE;
            XrBodyTrackerCreateInfoFB info{
                XR_TYPE_BODY_TRACKER_CREATE_INFO_FB};
            info.bodyJointSet = XR_BODY_JOINT_SET_DEFAULT_FB;
            XrResult brc = g_sample.create_body_tracker(handles.session, &info, &tracker);
            if (XR_FAILED(brc)) {
                info.bodyJointSet = XR_BODY_JOINT_SET_FULL_BODY_META;
                brc = g_sample.create_body_tracker(handles.session, &info, &tracker);
            }
            if (XR_FAILED(brc)) {
                problems.push_back("body tracker creation failed");
            } else {
                g_sample.body_tracker = tracker;
                g_sample.body_created = true;
                g_sample.body_joint_set =
                    info.bodyJointSet == XR_BODY_JOINT_SET_FULL_BODY_META
                        ? "full_body_meta"
                        : "default";
            }
        }
    }

    out.eye_created = g_sample.gaze_created;
    out.hand_created = g_sample.hand_created;
    out.body_created = g_sample.body_created;
    out.controllers_created = g_sample.controllers_created;
    out.body_joint_set = g_sample.body_joint_set;
    for (size_t i = 0; i < problems.size(); ++i) {
        if (i > 0) out.reason += "; ";
        out.reason += problems[i];
    }
    g_sample.created = true;
    return out;
}

SampleCallResult destroy_xr_capture() {
    if (!g_sample.created && g_sample.local_space == XR_NULL_HANDLE &&
        g_sample.action_set == XR_NULL_HANDLE &&
        g_sample.body_tracker == XR_NULL_HANDLE &&
        g_sample.hand_tracker[0] == XR_NULL_HANDLE &&
        g_sample.hand_tracker[1] == XR_NULL_HANDLE) {
        SampleCallResult out;
        out.kind = SampleKind::kOk;  // nothing created: nothing to do
        return out;
    }
    cleanup_sample();
    SampleCallResult out;
    out.kind = SampleKind::kOk;
    return out;
}

SampleResult sample_xr_capture(int64_t display_time_ns) {
    if (!g_sample.created) {
        return sample_error("Capture is not created — create it first");
    }
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return sample_error("No OpenXR session attached — attach first");
    }
    const XrTime time = static_cast<XrTime>(display_time_ns);

    SampleResult out;
    out.kind = SampleKind::kOk;
    out.timestamp_ns = display_time_ns;

    // Sync the actions first: without it the action states below
    // are stale. A failed sync fails the sample — the states would
    // be last frame's, and a sample must never carry those.
    if (g_sample.action_set != XR_NULL_HANDLE) {
        // XrActiveActionSet carries no type field in OpenXR 1.1
        // (just the set + subaction path).
        XrActiveActionSet active{};
        active.actionSet = g_sample.action_set;
        active.subactionPath = XR_NULL_PATH;
        XrActionsSyncInfo sync_info{XR_TYPE_ACTIONS_SYNC_INFO};
        sync_info.countActiveActionSets = 1;
        sync_info.activeActionSets = &active;
        const XrResult rc = xrSyncActions(handles.session, &sync_info);
        if (XR_FAILED(rc)) {
            return sample_xr_error("xrSyncActions failed", rc);
        }
    }

    if (g_sample.gaze_created) {
        locate_action_pose(handles.session, g_sample.gaze_action,
                           g_sample.gaze_subaction, g_sample.gaze_space,
                           g_sample.local_space, time, &out.gaze);
    }
    if (g_sample.controllers_created) {
        for (int i = 0; i < 2; ++i) {
            ControllerSample* side =
                i == 0 ? &out.left_controller : &out.right_controller;
            locate_action_pose(handles.session, g_sample.grip_action,
                               g_sample.hand_subaction[i],
                               g_sample.grip_space[i], g_sample.local_space, time,
                               &side->grip);
            locate_action_pose(handles.session, g_sample.aim_action,
                               g_sample.hand_subaction[i],
                               g_sample.aim_space[i], g_sample.local_space, time,
                               &side->aim);
            side->trigger = action_float(handles.session,
                                         g_sample.trigger_action,
                                         g_sample.hand_subaction[i]);
            side->grip_value = action_float(handles.session,
                                            g_sample.grip_value_action,
                                            g_sample.hand_subaction[i]);
        }
    }
    if (g_sample.hand_created) {
        for (int i = 0; i < 2; ++i) {
            HandSample* side = i == 0 ? &out.left_hand : &out.right_hand;
            XrHandJointLocationEXT locations[kSampleHandJointCount];
            XrHandJointLocationsEXT located{
                XR_TYPE_HAND_JOINT_LOCATIONS_EXT};
            located.jointCount = kSampleHandJointCount;
            located.jointLocations = locations;
            XrHandJointsLocateInfoEXT info{
                XR_TYPE_HAND_JOINTS_LOCATE_INFO_EXT};
            info.baseSpace = g_sample.local_space;
            info.time = time;
            if (XR_FAILED(g_sample.locate_hand_joints(g_sample.hand_tracker[i],
                                                       &info, &located)) ||
                located.isActive == XR_FALSE) {
                continue;
            }
            side->valid = false;
            for (int j = 0; j < kSampleHandJointCount; ++j) {
                side->joints[j].position[0] = locations[j].pose.position.x;
                side->joints[j].position[1] = locations[j].pose.position.y;
                side->joints[j].position[2] = locations[j].pose.position.z;
                side->joints[j].position_valid =
                    (locations[j].locationFlags &
                     XR_SPACE_LOCATION_POSITION_VALID_BIT) != 0;
                side->joints[j].orientation_valid =
                    (locations[j].locationFlags &
                     XR_SPACE_LOCATION_ORIENTATION_VALID_BIT) != 0;
                if (j == XR_HAND_JOINT_WRIST_EXT) {
                    side->wrist_orientation[0] = locations[j].pose.orientation.x;
                    side->wrist_orientation[1] = locations[j].pose.orientation.y;
                    side->wrist_orientation[2] = locations[j].pose.orientation.z;
                    side->wrist_orientation[3] = locations[j].pose.orientation.w;
                    side->wrist_orientation_valid =
                        side->joints[j].orientation_valid;
                    side->valid = side->joints[j].position_valid;
                }
            }
        }
    }
    if (g_sample.body_created) {
        XrBodyJointLocationFB locations[XR_BODY_JOINT_COUNT_FB];
        XrBodyJointLocationsFB located{XR_TYPE_BODY_JOINT_LOCATIONS_FB};
        located.jointCount = XR_BODY_JOINT_COUNT_FB;
        located.jointLocations = locations;
        XrBodyJointsLocateInfoFB info{XR_TYPE_BODY_JOINTS_LOCATE_INFO_FB};
        info.baseSpace = g_sample.local_space;
        info.time = time;
        if (XR_SUCCEEDED(g_sample.locate_body_joints(g_sample.body_tracker,
                                                      &info, &located)) &&
            located.isActive == XR_TRUE) {
            out.body_valid = true;
            for (int i = 0; i < kSampleBodyJointCount; ++i) {
                const int fb = kSampleBodyJointFbIndices[i];
                BodyJointSample* joint = &out.body_joints[i];
                joint->position[0] = locations[fb].pose.position.x;
                joint->position[1] = locations[fb].pose.position.y;
                joint->position[2] = locations[fb].pose.position.z;
                joint->orientation[0] = locations[fb].pose.orientation.x;
                joint->orientation[1] = locations[fb].pose.orientation.y;
                joint->orientation[2] = locations[fb].pose.orientation.z;
                joint->orientation[3] = locations[fb].pose.orientation.w;
                joint->valid =
                    (locations[fb].locationFlags &
                     XR_SPACE_LOCATION_POSITION_VALID_BIT) != 0 &&
                    (locations[fb].locationFlags &
                     XR_SPACE_LOCATION_ORIENTATION_VALID_BIT) != 0;
            }
        }
    }
    return out;
}

bool xr_capture_created() { return g_sample.created; }

#else  // no OpenXR SDK at build time

SampleCreateResult create_xr_capture() {
    SampleCreateResult out;
    out.kind = SampleKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no capture sampling on this build";
    out.has_xr_result = false;
    return out;
}

SampleCallResult destroy_xr_capture() {
    SampleCallResult out;
    out.kind = SampleKind::kOk;  // stub: nothing was ever created
    return out;
}

SampleResult sample_xr_capture(int64_t /* display_time_ns */) {
    SampleResult out;
    out.kind = SampleKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no capture sampling on this build";
    return out;
}

bool xr_capture_created() { return false; }

#endif

}  // namespace lpquest
