// xr_filament.h — Filament on the XR session's Vulkan device (zero-copy, part 1).
//
// M2 step: the native platform that lets a Filament Engine run on
// the Vulkan device the OpenXR session already owns, and render
// straight into the runtime's swapchain images instead of the
// host-staging copy (xr_copy.cpp). This file is part 1 only: it
// creates the platform object from the attached session's Vulkan
// handles and maps Filament's swapchain calls (create / acquire /
// present / bundle) onto the XR swapchains. It does NOT create an
// Engine — Engine::create(Backend::VULKAN, platform,
// sharedContext) is the follow-up step, which also rewires the
// renderer and retires the copy path. Until then the live render
// path is still the copy; this platform is created best-effort by
// the activity and reported on its status line.
//
// Same honesty rules as the probe / session / swapchain modules:
// a result returns a kind, never crashes, and never invents a
// native result code. has_xr_result is 1 only when a real OpenXR
// call produced the code. A failure that is this code's own check
// (no session attached, already created, no Vulkan device) carries
// no code at all.
//
// One platform at a time: the native state is a single static
// platform, bound to the session from xr_session.h. create() while
// created returns kError ("already created") — never a second
// platform, never a leak. destroy() is safe to call when nothing
// is created (a success, not an error). The platform never owns
// the Vulkan instance / device / queue or the XrSwapchains: the
// session module owns the Vulkan lifetime and the swapchain module
// owns the swapchains — the platform only borrows their handles,
// and a destroy() never destroys them. The platform must outlive
// any Engine built on it (the Engine step owns that ordering).
// All entry points are safe to call in any order; calls that make
// no sense in the current state return kError with a reason.
#pragma once

#include <cstdint>
#include <string>

#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
// The platform + shared-context accessors below need the Filament
// types; declared in the real build only, and any translation unit
// that includes this header in the real build has the Filament
// 1.81.0 headers on its include path (see hidden_files/verify.sh
// / CMakeLists.txt). The BlueVK.h the platform header includes is
// NOT shipped in Filament 1.81.0's native include tree — the
// 3-line shim in filament-shim/ supplies the Vulkan types it
// needs (no bluevk:: symbol is referenced; see that file).
#include <backend/platforms/VulkanPlatform.h>
#endif

namespace lpquest {

enum class FilamentPlatformKind : int32_t {
    kReady = 0,
    kAbsent = 1,         // no session attached to build the platform on
    kLoaderMissing = 2,  // built without the OpenXR SDK or Filament headers
    kError = 3,          // a session answered but the platform could not be built
};

struct FilamentPlatformResult {
    FilamentPlatformKind kind = FilamentPlatformKind::kAbsent;
    std::string reason;  // human text for absent / missing / error
    bool has_xr_result = false;
    int32_t xr_result = 0;
};

// A destroy call result: ok is true on success, with the same
// code rules as FilamentPlatformResult (no code is ever carried:
// destroy makes no OpenXR call that can produce one).
struct FilamentPlatformCallResult {
    bool ok = false;
    std::string reason;
};

// Builds the platform from the attached session's Vulkan handles
// (xr_session_vulkan_handles(): instance / physical device /
// device / graphics queue family, queue index 0 — the session
// module's binding used index 0, see xr_session.cpp). With
// LINKPOINT_QUEST_HAVE_OPENXR + LINKPOINT_QUEST_HAVE_FILAMENT
// this runs the real build; without either it returns the honest
// shipped-stub answer: kLoaderMissing, no code. Requires an
// attached session; a failed create leaves nothing behind. Never
// throws.
FilamentPlatformResult xr_filament_platform_create();

// Destroys the platform (never the Vulkan handles or the
// swapchains it borrowed). Safe to call when nothing is created —
// that is a success with an empty reason, not an error. Never
// throws.
FilamentPlatformCallResult xr_filament_platform_destroy();

// Whether a platform is currently created (for the host test and
// for the JNI layer's own bookkeeping; the Kotlin side does not
// depend on it).
bool xr_filament_platform_created();

#if defined(LINKPOINT_QUEST_HAVE_OPENXR) && defined(LINKPOINT_QUEST_HAVE_FILAMENT)
// The platform object, for the Engine step's
// Engine::create(Backend::VULKAN, platform, sharedContext).
// Null when nothing is created. The platform module keeps owning
// the lifetime — the Engine step never destroys it, and must
// destroy its Engine before this platform is destroyed.
filament::backend::VulkanPlatform* xr_filament_platform();

// The shared context the Engine step passes alongside the
// platform: the session's Vulkan handles, filled in by create().
// Null when nothing is created. The platform module keeps owning
// it — it must outlive the Engine, like the platform itself.
const filament::backend::VulkanPlatform::VulkanSharedContext*
xr_filament_shared_context();
#endif

}  // namespace lpquest
