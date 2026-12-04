// bluevk/BlueVK.h — SHIM, not the upstream header.
//
// Filament 1.81.0's released native include tree
// (filament-v1.81.0-android-native.tgz and the Linux tools tgz,
// both already on the dev VM) does NOT ship BlueVK.h, but
// <backend/platforms/VulkanPlatform.h> includes it. The only
// thing that header needs from BlueVK.h is the Vulkan types —
// no bluevk:: symbol is referenced by VulkanPlatform.h or by any
// header it pulls in (verified by grep over the 1.81.0 include
// tree, Dec 4, 2026) — so this shim, which only includes
// <vulkan/vulkan.h>, is sufficient to compile a VulkanPlatform
// subclass. The real BlueVK function table lives inside
// libbackend.a; this translation unit never references it.
//
// If a later Filament release ships BlueVK.h, delete this file
// and point the include path at the real tree instead — nothing
// else changes. Never extend this shim with bluevk:: declarations:
// any TU that needs the function table must link the backend and
// include the real header.
#pragma once

#include <vulkan/vulkan.h>
