// xr_frame.cpp — see xr_frame.h. Two builds:
//
//  * LINKPOINT_QUEST_HAVE_OPENXR: real frame loop against the
//    OpenXR loader (SDK 1.1.65, the pin in docs/SEAM.md).
//    xrWaitFrame / xrBeginFrame / xrLocateViews (+ xrLocateSpace
//    for the head pose) / xrEndFrame, with the LOCAL + VIEW
//    reference spaces the locate calls need and an xrPollEvent
//    drain for the session-state changes that stop the loop.
//    Written against the OpenXR 1.x spec and
//    UNVERIFIED-ON-DEVICE until it runs on a Quest.
//  * otherwise: the honest no-runtime stub — create / wait /
//    begin / locate / end / poll answer kLoaderMissing, destroy
//    succeeds (nothing was ever created).
//
// The frame loop borrows the session from xr_session.cpp (via
// xr_session_handles()) and the swapchain handles from
// xr_swapchain.cpp (via xr_swapchain_handle() /
// xr_swapchain_view()); the session module owns the session
// lifetime, and its cleanup destroys the frame spaces first, so
// a live space can never outlive its session.
#include "xr_frame.h"

#include "xr_quad.h"
#include "xr_session.h"
#include "xr_swapchain.h"

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
// XR_USE_GRAPHICS_API_VULKAN must be defined before
// openxr_platform.h. The Vulkan header comes first so the
// VkFormat values are declared (the frame module itself makes no
// Vulkan calls, but xr_swapchain.h needs the types).
#define XR_USE_GRAPHICS_API_VULKAN
#include <vulkan/vulkan.h>
#include <openxr/openxr.h>
#include <openxr/openxr_platform.h>

#include <cstring>
#endif

namespace lpquest {

const char* frame_session_state_name(FrameSessionState state) {
    switch (state) {
        case FrameSessionState::kNone: return "NONE";
        case FrameSessionState::kIdle: return "IDLE";
        case FrameSessionState::kReady: return "READY";
        case FrameSessionState::kSynchronized: return "SYNCHRONIZED";
        case FrameSessionState::kVisible: return "VISIBLE";
        case FrameSessionState::kFocused: return "FOCUSED";
        case FrameSessionState::kStopping: return "STOPPING";
        case FrameSessionState::kExiting: return "EXITING";
        case FrameSessionState::kLossPending: return "LOSS_PENDING";
    }
    return "NONE";
}

#if defined(LINKPOINT_QUEST_HAVE_OPENXR)

namespace {

// The one frame loop. All handles start empty; cleanup destroys
// in reverse creation order, guarded per handle. The located
// views are cached per frame so xrEndFrame can build its
// projection layer from the same poses the renderer used —
// Kotlin never passes poses back through JNI.
struct FrameState {
    XrSpace local_space = XR_NULL_HANDLE;
    XrSpace view_space = XR_NULL_HANDLE;
    bool frame_begun = false;
    bool views_located = false;
    XrTime display_time = 0;
    XrPosef head_pose{};
    uint32_t head_flags = 0;
    XrView views[2];
    uint32_t view_count = 0;
};

FrameState g_frame;

// Destroys the frame spaces and resets the state. Safe to call
// on a half-built state (a failed create) and on an empty one.
// The frame flags reset too: a destroyed space ends any frame
// that was in flight with it.
void cleanup_frame_spaces() {
    if (g_frame.view_space != XR_NULL_HANDLE) {
        xrDestroySpace(g_frame.view_space);
        g_frame.view_space = XR_NULL_HANDLE;
    }
    if (g_frame.local_space != XR_NULL_HANDLE) {
        xrDestroySpace(g_frame.local_space);
        g_frame.local_space = XR_NULL_HANDLE;
    }
    g_frame.frame_begun = false;
    g_frame.views_located = false;
    g_frame.display_time = 0;
    g_frame.head_flags = 0;
    g_frame.view_count = 0;
}

FrameCallResult call_error(const std::string& reason) {
    FrameCallResult out;
    out.kind = FrameKind::kError;
    out.reason = reason;
    return out;
}

FrameCallResult call_xr_error(const std::string& reason, XrResult rc) {
    FrameCallResult out = call_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

FrameWaitResult wait_error(const std::string& reason) {
    FrameWaitResult out;
    out.kind = FrameKind::kError;
    out.reason = reason;
    return out;
}

FrameWaitResult wait_xr_error(const std::string& reason, XrResult rc) {
    FrameWaitResult out = wait_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

FrameViewsResult views_error(const std::string& reason) {
    FrameViewsResult out;
    out.kind = FrameKind::kError;
    out.reason = reason;
    return out;
}

FrameViewsResult views_xr_error(const std::string& reason, XrResult rc) {
    FrameViewsResult out = views_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

FrameEventsResult events_error(const std::string& reason) {
    FrameEventsResult out;
    out.kind = FrameKind::kError;
    out.reason = reason;
    return out;
}

FrameEventsResult events_xr_error(const std::string& reason, XrResult rc) {
    FrameEventsResult out = events_error(reason);
    out.has_xr_result = true;
    out.xr_result = static_cast<int32_t>(rc);
    return out;
}

bool spaces_created() {
    return g_frame.local_space != XR_NULL_HANDLE &&
           g_frame.view_space != XR_NULL_HANDLE;
}

// The identity pose for a reference space: at the origin, facing
// the runtime's forward. XrPosef is {orientation, position}.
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

FrameSessionState map_session_state(XrSessionState state) {
    switch (state) {
        case XR_SESSION_STATE_IDLE: return FrameSessionState::kIdle;
        case XR_SESSION_STATE_READY: return FrameSessionState::kReady;
        case XR_SESSION_STATE_SYNCHRONIZED:
            return FrameSessionState::kSynchronized;
        case XR_SESSION_STATE_VISIBLE: return FrameSessionState::kVisible;
        case XR_SESSION_STATE_FOCUSED: return FrameSessionState::kFocused;
        case XR_SESSION_STATE_STOPPING: return FrameSessionState::kStopping;
        case XR_SESSION_STATE_EXITING: return FrameSessionState::kExiting;
        case XR_SESSION_STATE_LOSS_PENDING:
            return FrameSessionState::kLossPending;
        default: return FrameSessionState::kNone;
    }
}

}  // namespace

FrameCallResult create_xr_frame_spaces() {
    if (spaces_created()) {
        return call_error("Frame spaces are already created");
    }
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return call_error("No OpenXR session attached — attach first");
    }
    const XrPosef identity = identity_pose();
    XrReferenceSpaceCreateInfo local_info{
        XR_TYPE_REFERENCE_SPACE_CREATE_INFO};
    local_info.referenceSpaceType = XR_REFERENCE_SPACE_TYPE_LOCAL;
    local_info.poseInReferenceSpace = identity;
    XrSpace local_space = XR_NULL_HANDLE;
    XrResult rc =
        xrCreateReferenceSpace(handles.session, &local_info, &local_space);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrCreateReferenceSpace (LOCAL) failed", rc);
    }
    g_frame.local_space = local_space;
    XrReferenceSpaceCreateInfo view_info{
        XR_TYPE_REFERENCE_SPACE_CREATE_INFO};
    view_info.referenceSpaceType = XR_REFERENCE_SPACE_TYPE_VIEW;
    view_info.poseInReferenceSpace = identity;
    XrSpace view_space = XR_NULL_HANDLE;
    rc = xrCreateReferenceSpace(handles.session, &view_info, &view_space);
    if (XR_FAILED(rc)) {
        FrameCallResult out =
            call_xr_error("xrCreateReferenceSpace (VIEW) failed", rc);
        cleanup_frame_spaces();
        return out;
    }
    g_frame.view_space = view_space;
    FrameCallResult out;
    out.kind = FrameKind::kOk;
    return out;
}

FrameCallResult destroy_xr_frame_spaces() {
    if (!spaces_created() && g_frame.local_space == XR_NULL_HANDLE &&
        g_frame.view_space == XR_NULL_HANDLE) {
        FrameCallResult out;
        out.kind = FrameKind::kOk;  // nothing created: nothing to do
        return out;
    }
    cleanup_frame_spaces();
    FrameCallResult out;
    out.kind = FrameKind::kOk;
    return out;
}

FrameWaitResult wait_xr_frame() {
    if (xr_session_handles().session == XR_NULL_HANDLE) {
        return wait_error("No OpenXR session attached — attach first");
    }
    if (!spaces_created()) {
        return wait_error("No frame spaces created — create them first");
    }
    XrFrameState frame_state{XR_TYPE_FRAME_STATE};
    const XrResult rc = xrWaitFrame(xr_session_handles().session, nullptr,
                                    &frame_state);
    if (XR_FAILED(rc)) {
        return wait_xr_error("xrWaitFrame failed", rc);
    }
    g_frame.display_time = frame_state.predictedDisplayTime;
    g_frame.views_located = false;
    FrameWaitResult out;
    out.kind = FrameKind::kOk;
    out.should_render = frame_state.shouldRender == XR_TRUE;
    out.predicted_display_time_ns =
        static_cast<int64_t>(frame_state.predictedDisplayTime);
    out.predicted_display_period_ns =
        static_cast<int64_t>(frame_state.predictedDisplayPeriod);
    return out;
}

FrameCallResult begin_xr_frame() {
    if (xr_session_handles().session == XR_NULL_HANDLE) {
        return call_error("No OpenXR session attached — attach first");
    }
    if (!spaces_created()) {
        return call_error("No frame spaces created — create them first");
    }
    if (g_frame.frame_begun) {
        return call_error("Frame is already begun — end it first");
    }
    const XrResult rc =
        xrBeginFrame(xr_session_handles().session, nullptr);
    if (XR_FAILED(rc)) {
        return call_xr_error("xrBeginFrame failed", rc);
    }
    g_frame.frame_begun = true;
    FrameCallResult out;
    out.kind = FrameKind::kOk;
    return out;
}

FrameViewsResult locate_xr_views(int64_t display_time_ns) {
    if (xr_session_handles().session == XR_NULL_HANDLE) {
        return views_error("No OpenXR session attached — attach first");
    }
    if (!spaces_created()) {
        return views_error("No frame spaces created — create them first");
    }
    if (!g_frame.frame_begun) {
        return views_error("No frame begun — begin the frame first");
    }
    if (display_time_ns !=
        static_cast<int64_t>(g_frame.display_time)) {
        return views_error(
            "Locate display time does not match the waited frame's "
            "predicted display time");
    }
    const XrTime display_time = static_cast<XrTime>(display_time_ns);
    const XrSession session = xr_session_handles().session;

    // 1. The head pose: locate the VIEW space in the LOCAL space.
    XrSpaceLocation location{XR_TYPE_SPACE_LOCATION};
    XrResult rc = xrLocateSpace(g_frame.view_space, g_frame.local_space,
                                display_time, &location);
    if (XR_FAILED(rc)) {
        return views_xr_error("xrLocateSpace (head pose) failed", rc);
    }
    g_frame.head_pose = location.pose;
    g_frame.head_flags = location.locationFlags;

    // 2. The per-eye poses + FOVs. PRIMARY_STEREO is two views;
    // anything else is an error, never a half-built frame.
    XrViewLocateInfo locate_info{XR_TYPE_VIEW_LOCATE_INFO};
    locate_info.viewConfigurationType =
        XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO;
    locate_info.displayTime = display_time;
    locate_info.space = g_frame.local_space;
    XrViewState view_state{XR_TYPE_VIEW_STATE};
    XrView views[2];
    views[0].type = XR_TYPE_VIEW;
    views[0].next = nullptr;
    views[1].type = XR_TYPE_VIEW;
    views[1].next = nullptr;
    uint32_t view_count = 0;
    rc = xrLocateViews(session, &locate_info, &view_state, 2, &view_count,
                       views);
    if (XR_FAILED(rc)) {
        return views_xr_error("xrLocateViews failed", rc);
    }
    if (view_count != 2) {
        return views_error(
            "Runtime located " + std::to_string(view_count) +
            " PRIMARY_STEREO views, expected 2");
    }
    g_frame.view_count = view_count;
    g_frame.views[0] = views[0];
    g_frame.views[1] = views[1];
    g_frame.views_located = true;

    FrameViewsResult out;
    out.kind = FrameKind::kOk;
    out.head_position[0] = location.pose.position.x;
    out.head_position[1] = location.pose.position.y;
    out.head_position[2] = location.pose.position.z;
    out.head_orientation[0] = location.pose.orientation.x;
    out.head_orientation[1] = location.pose.orientation.y;
    out.head_orientation[2] = location.pose.orientation.z;
    out.head_orientation[3] = location.pose.orientation.w;
    out.head_position_valid =
        (location.locationFlags &
         XR_SPACE_LOCATION_POSITION_VALID_BIT) != 0;
    out.head_orientation_valid =
        (location.locationFlags &
         XR_SPACE_LOCATION_ORIENTATION_VALID_BIT) != 0;
    for (uint32_t i = 0; i < 2; ++i) {
        FrameView view;
        view.position[0] = views[i].pose.position.x;
        view.position[1] = views[i].pose.position.y;
        view.position[2] = views[i].pose.position.z;
        view.orientation[0] = views[i].pose.orientation.x;
        view.orientation[1] = views[i].pose.orientation.y;
        view.orientation[2] = views[i].pose.orientation.z;
        view.orientation[3] = views[i].pose.orientation.w;
        view.fov_left = views[i].fov.angleLeft;
        view.fov_right = views[i].fov.angleRight;
        view.fov_up = views[i].fov.angleUp;
        view.fov_down = views[i].fov.angleDown;
        view.position_valid =
            (view_state.viewStateFlags &
             XR_VIEW_STATE_POSITION_VALID_BIT) != 0;
        view.orientation_valid =
            (view_state.viewStateFlags &
             XR_VIEW_STATE_ORIENTATION_VALID_BIT) != 0;
        out.views.push_back(view);
    }
    return out;
}

FrameCallResult end_xr_frame(int32_t left_image_index,
                             int32_t right_image_index, bool has_layers,
                             const XrQuadLayer* quad) {
    if (xr_session_handles().session == XR_NULL_HANDLE) {
        return call_error("No OpenXR session attached — attach first");
    }
    if (!g_frame.frame_begun) {
        return call_error("No frame begun — begin the frame first");
    }
    if (has_layers && !g_frame.views_located) {
        return call_error(
            "No located views for this frame — locate first");
    }
    if (has_layers && quad != nullptr && quad->image_index < 0) {
        return call_error(
            "Quad layer has no image index — acquire one first");
    }
    if (has_layers && quad != nullptr &&
        (quad->width_m <= 0.0 || quad->height_m <= 0.0)) {
        return call_error("Quad layer size must be positive");
    }

    // The layer (when wanted) is built from the located views of
    // this frame: same poses + FOVs the renderer used, the
    // swapchain images the driver acquired, full-image rects. The
    // images must already be released by the driver — the spec
    // requires release before xrEndFrame, and the driver releases
    // in its finally after the copy.
    XrCompositionLayerProjection layer{
        XR_TYPE_COMPOSITION_LAYER_PROJECTION};
    layer.space = g_frame.local_space;
    XrCompositionLayerProjectionView layer_views[2];
    const int32_t image_indices[2] = {left_image_index, right_image_index};
    if (has_layers) {
        for (uint32_t i = 0; i < 2; ++i) {
            const SwapchainViewFacts facts = xr_swapchain_view(i);
            if (!facts.ok) {
                return call_error(
                    "Cannot end frame with layers: " + facts.reason);
            }
            if (image_indices[i] < 0 ||
                image_indices[i] >=
                    static_cast<int32_t>(facts.view.image_count)) {
                return call_error(
                    "Swapchain image index out of range for view " +
                    std::to_string(i));
            }
            const XrSwapchainHandle sc = xr_swapchain_handle(i);
            if (!sc.ok) {
                return call_error(
                    "Cannot end frame with layers: " + sc.reason);
            }
            layer_views[i].type =
                XR_TYPE_COMPOSITION_LAYER_PROJECTION_VIEW;
            layer_views[i].next = nullptr;
            layer_views[i].pose = g_frame.views[i].pose;
            layer_views[i].fov = g_frame.views[i].fov;
            layer_views[i].subImage.swapchain = sc.handle;
            layer_views[i].subImage.imageRect.offset.x = 0;
            layer_views[i].subImage.imageRect.offset.y = 0;
            layer_views[i].subImage.imageRect.extent.width =
                static_cast<int32_t>(facts.view.width);
            layer_views[i].subImage.imageRect.extent.height =
                static_cast<int32_t>(facts.view.height);
            layer_views[i].subImage.imageArrayIndex =
                static_cast<uint32_t>(image_indices[i]);
        }
        layer.viewCount = 2;
        layer.views = layer_views;
    }

    // The login panel's quad layer, when the frame carries one:
    // validated against the quad swapchain's facts (never against
    // a number the caller invented), posed in the LOCAL space from
    // the Kotlin controller, full-image rect, visible to both eyes.
    // The image was already released by the acquire-fill-release
    // call — the spec requires release before xrEndFrame, and the
    // projection images were released the same way.
    XrCompositionLayerQuad quad_layer{
        XR_TYPE_COMPOSITION_LAYER_QUAD};
    if (has_layers && quad != nullptr) {
        const QuadViewFacts quad_facts = xr_quad_view();
        if (!quad_facts.ok) {
            return call_error(
                "Cannot end frame with a quad layer: " +
                quad_facts.reason);
        }
        if (quad->image_index >=
            static_cast<int32_t>(quad_facts.view.image_count)) {
            return call_error("Quad swapchain image index out of range");
        }
        const XrQuadSwapchainHandle quad_sc = xr_quad_swapchain_handle();
        if (!quad_sc.ok) {
            return call_error(
                "Cannot end frame with a quad layer: " + quad_sc.reason);
        }
        quad_layer.space = g_frame.local_space;
        quad_layer.eyeVisibility = XR_EYE_VISIBILITY_BOTH;
        quad_layer.subImage.swapchain = quad_sc.handle;
        quad_layer.subImage.imageRect.offset.x = 0;
        quad_layer.subImage.imageRect.offset.y = 0;
        quad_layer.subImage.imageRect.extent.width =
            static_cast<int32_t>(quad_facts.view.width);
        quad_layer.subImage.imageRect.extent.height =
            static_cast<int32_t>(quad_facts.view.height);
        quad_layer.subImage.imageArrayIndex =
            static_cast<uint32_t>(quad->image_index);
        quad_layer.pose.position.x = static_cast<float>(quad->position[0]);
        quad_layer.pose.position.y = static_cast<float>(quad->position[1]);
        quad_layer.pose.position.z = static_cast<float>(quad->position[2]);
        quad_layer.pose.orientation.x =
            static_cast<float>(quad->orientation[0]);
        quad_layer.pose.orientation.y =
            static_cast<float>(quad->orientation[1]);
        quad_layer.pose.orientation.z =
            static_cast<float>(quad->orientation[2]);
        quad_layer.pose.orientation.w =
            static_cast<float>(quad->orientation[3]);
        quad_layer.size.width = static_cast<float>(quad->width_m);
        quad_layer.size.height = static_cast<float>(quad->height_m);
    }

    XrFrameEndInfo end_info{XR_TYPE_FRAME_END_INFO};
    end_info.displayTime = g_frame.display_time;
    end_info.environmentBlendMode = XR_ENVIRONMENT_BLEND_MODE_OPAQUE;
    // Layers composite back-to-front in array order: the
    // projection layer first, the panel quad after it, so the
    // panel sits in front of the world.
    const bool with_quad = has_layers && quad != nullptr;
    end_info.layerCount = has_layers ? (with_quad ? 2 : 1) : 0;
    const XrCompositionLayerBaseHeader* layers[2] = {
        reinterpret_cast<const XrCompositionLayerBaseHeader*>(&layer),
        reinterpret_cast<const XrCompositionLayerBaseHeader*>(&quad_layer)};
    end_info.layers = has_layers ? layers : nullptr;
    const XrResult rc =
        xrEndFrame(xr_session_handles().session, &end_info);
    // The frame is over either way — a failed end still ends the
    // frame (or the session is gone), so a second end is never
    // attempted on this frame.
    g_frame.frame_begun = false;
    g_frame.views_located = false;
    if (XR_FAILED(rc)) {
        return call_xr_error("xrEndFrame failed", rc);
    }
    FrameCallResult out;
    out.kind = FrameKind::kOk;
    return out;
}

FrameEventsResult poll_xr_events() {
    const XrSessionHandles handles = xr_session_handles();
    if (handles.session == XR_NULL_HANDLE) {
        return events_error("No OpenXR session attached — attach first");
    }
    // Bounded drain: the loop polls once per frame, so a runtime
    // flooding the queue must not stall it.
    FrameEventsResult out;
    out.kind = FrameKind::kOk;
    for (int i = 0; i < 32; ++i) {
        XrEventDataBuffer buffer{};
        buffer.type = XR_TYPE_EVENT_DATA_BUFFER;
        const XrResult rc =
            xrPollEvent(handles.instance, &buffer);
        if (rc == XR_EVENT_UNAVAILABLE) {
            break;  // queue empty — not an error
        }
        if (XR_FAILED(rc)) {
            return events_xr_error("xrPollEvent failed", rc);
        }
        const XrEventDataBaseHeader* header =
            reinterpret_cast<const XrEventDataBaseHeader*>(&buffer);
        if (header->type ==
            XR_TYPE_EVENT_DATA_SESSION_STATE_CHANGED) {
            const XrEventDataSessionStateChanged* event =
                reinterpret_cast<const XrEventDataSessionStateChanged*>(
                    &buffer);
            out.state = map_session_state(event->state);
            out.state_changed = true;
        } else if (header->type ==
                   XR_TYPE_EVENT_DATA_INSTANCE_LOSS_PENDING) {
            // The instance is about to be lost — the loop stops
            // the same way it does for a session LOSS_PENDING.
            out.state = FrameSessionState::kLossPending;
            out.state_changed = true;
        }
        // Every other event type is drained and ignored: the loop
        // only acts on session state.
    }
    return out;
}

bool xr_frame_spaces_created() { return spaces_created(); }

bool xr_frame_begun() { return g_frame.frame_begun; }

#else  // no OpenXR SDK at build time

FrameCallResult create_xr_frame_spaces() {
    FrameCallResult out;
    out.kind = FrameKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no frame loop on this build";
    out.has_xr_result = false;
    return out;
}

FrameCallResult destroy_xr_frame_spaces() {
    FrameCallResult out;
    out.kind = FrameKind::kOk;  // stub: nothing was ever created
    return out;
}

FrameWaitResult wait_xr_frame() {
    FrameWaitResult out;
    out.kind = FrameKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no frame loop on this build";
    out.has_xr_result = false;
    return out;
}

FrameCallResult begin_xr_frame() {
    FrameCallResult out;
    out.kind = FrameKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no frame loop on this build";
    out.has_xr_result = false;
    return out;
}

FrameViewsResult locate_xr_views(int64_t /* display_time_ns */) {
    FrameViewsResult out;
    out.kind = FrameKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no frame loop on this build";
    out.has_xr_result = false;
    return out;
}

FrameCallResult end_xr_frame(int32_t /* left_image_index */,
                             int32_t /* right_image_index */,
                             bool /* has_layers */,
                             const XrQuadLayer* /* quad */) {
    FrameCallResult out;
    out.kind = FrameKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no frame loop on this build";
    out.has_xr_result = false;
    return out;
}

FrameEventsResult poll_xr_events() {
    FrameEventsResult out;
    out.kind = FrameKind::kLoaderMissing;
    out.reason =
        "Native OpenXR loader library (quest_xr) was built without the "
        "OpenXR SDK — no frame loop on this build";
    out.has_xr_result = false;
    return out;
}

bool xr_frame_spaces_created() { return false; }

bool xr_frame_begun() { return false; }

#endif

}  // namespace lpquest
