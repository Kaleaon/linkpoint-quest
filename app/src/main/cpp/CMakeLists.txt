# linkpoint-quest native OpenXR probe (libquest_xr).
#
# Optional at configure time, mirroring the oculus shell: without
# the OpenXR SDK the library still builds with the honest no-runtime
# probe stub (LINKPOINT_QUEST_HAVE_OPENXR undefined) — the app
# launches, probes, and says no runtime was found. With the SDK
# (the org.khronos.openxr:openxr_loader_for_android AAR in
# app/build.gradle.kts, whose prefab module publishes the OpenXR
# package) the real probe links the loader and enumerates extensions
# + creates an instance.
#
# Gradle invokes this through externalNativeBuild in
# app/build.gradle.kts; it is never run on the dev VM (Gradle does
# not run there). The NDK compile check in hidden_files/verify.sh
# compiles the same sources directly against the vendored OpenXR
# 1.1.65 headers in ~/workspace/tools/openxr.
cmake_minimum_required(VERSION 3.18.1)
project(linkpoint-quest-xr)

add_library(quest_xr SHARED
    xr_probe.cpp
    xr_probe_jni.cpp
    xr_session.cpp
    xr_session_jni.cpp
    xr_swapchain.cpp
    xr_swapchain_jni.cpp
    xr_copy.cpp
    xr_copy_jni.cpp
    xr_frame.cpp
    xr_frame_jni.cpp)
target_include_directories(quest_xr PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})

find_package(OpenXR QUIET)
if(OpenXR_FOUND)
    set(LPQUEST_HAVE_OPENXR ON)
    message(STATUS "linkpoint-quest: OpenXR SDK found — building the real probe")
else()
    set(LPQUEST_HAVE_OPENXR OFF)
    message(STATUS "linkpoint-quest: OpenXR SDK not found — building with "
                   "the no-runtime probe stub (honest Absent, no fake session)")
endif()

if(LPQUEST_HAVE_OPENXR)
    target_compile_definitions(quest_xr PRIVATE LINKPOINT_QUEST_HAVE_OPENXR)
    # The session attach calls the Vulkan API directly (queue-family
    # selection, vkDestroyDevice / vkDestroyInstance); the NDK
    # sysroot ships libvulkan.so for the link. The stub build makes
    # no Vulkan calls and links none.
    target_link_libraries(quest_xr OpenXR::openxr_loader vulkan log)
endif()
