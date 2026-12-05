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
# app/build.gradle.kts (first build attempted Dec 5, 2026 — see
# docs/GRADLE-BUILD.md). The NDK compile check in
# hidden_files/verify.sh compiles the same sources directly
# against the vendored OpenXR 1.1.65 headers in
# ~/workspace/tools/openxr.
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
    xr_frame_jni.cpp
    xr_quad.cpp
    xr_quad_jni.cpp
    xr_sample.cpp
    xr_sample_jni.cpp
    xr_face.cpp
    xr_face_jni.cpp
    xr_filament.cpp
    xr_filament_jni.cpp)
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

# Filament native C++ (zero-copy platform, M2 — docs/M2-ZEROCOPY.md):
# the filament-android AAR only ships the Java API's
# libfilament-jni.so, NOT the C++ static libs. Those come from the
# extracted filament-v1.81.0-android-native.tgz: point
# FILAMENT_NATIVE_DIR at its root (it holds filament/include +
# filament/lib/<abi>). Without it the platform builds as the honest
# stub (kLoaderMissing) — the app still builds and VR still runs on
# the host-staging copy path. The Gradle build runs on the dev VM
# since Dec 5, 2026 (see docs/GRADLE-BUILD.md); the link itself is
# UNVERIFIED until a build passes the dir.
set(FILAMENT_NATIVE_DIR "" CACHE PATH
    "Filament android-native root (filament/include + filament/lib/<abi>)")
if(FILAMENT_NATIVE_DIR
        AND EXISTS "${FILAMENT_NATIVE_DIR}/filament/include/backend/platforms/VulkanPlatform.h"
        AND EXISTS "${FILAMENT_NATIVE_DIR}/filament/lib/${ANDROID_ABI}/libbackend.a")
    set(LPQUEST_HAVE_FILAMENT ON)
    message(STATUS "linkpoint-quest: Filament native libs found at "
                   "${FILAMENT_NATIVE_DIR} — building the real Vulkan platform")
else()
    set(LPQUEST_HAVE_FILAMENT OFF)
    message(STATUS "linkpoint-quest: Filament native libs not found "
                   "(set FILAMENT_NATIVE_DIR) — building the platform stub "
                   "(honest LoaderMissing, copy path still live)")
endif()

# Filament Java API's libfilament-jni.so (zero-copy Engine step,
# M2 part 2 — docs/M2-ZEROCOPY-PART2.md): the Engine must be built
# by the code in libfilament-jni.so, never by a second, statically
# linked copy — the Java renderer and world scene create entities
# through the JNI copy's utils::EntityManager singleton, and an
# Engine from another copy would look those entities up in a
# different singleton. Point FILAMENT_JNI_DIR at the directory
# holding the AAR's extracted jni/<abi>/libfilament-jni.so (unzip
# filament-v1.81.0-android.aar). Without it the Engine step builds
# as the honest stub (LoaderMissing) — the app still builds and VR
# still runs on the host-staging copy path. The Gradle build runs
# on the dev VM since Dec 5, 2026 (see docs/GRADLE-BUILD.md); the
# link itself is UNVERIFIED until a build passes the dir.
set(FILAMENT_JNI_DIR "" CACHE PATH
    "Directory holding the filament AAR's jni/<abi>/libfilament-jni.so")
if(FILAMENT_JNI_DIR
        AND EXISTS "${FILAMENT_JNI_DIR}/jni/${ANDROID_ABI}/libfilament-jni.so")
    set(LPQUEST_HAVE_FILAMENT_JNI ON)
    message(STATUS "linkpoint-quest: Filament JNI lib found at "
                   "${FILAMENT_JNI_DIR} — building the real Engine step")
else()
    set(LPQUEST_HAVE_FILAMENT_JNI OFF)
    message(STATUS "linkpoint-quest: Filament JNI lib not found "
                   "(set FILAMENT_JNI_DIR) — building the Engine stub "
                   "(honest LoaderMissing, copy path still live)")
endif()

if(LPQUEST_HAVE_FILAMENT)
    target_compile_definitions(quest_xr PRIVATE LINKPOINT_QUEST_HAVE_FILAMENT)
    # Filament's native libs are built without RTTI: libbackend.a
    # defines VulkanPlatform's vtable but no typeinfo for it, so a
    # TU compiled with RTTI fails at link time on "undefined
    # symbol: typeinfo for filament::backend::VulkanPlatform"
    # (proven by the host test link, Dec 4, 2026 — see
    # docs/M2-ZEROCOPY.md). The platform TU matches Filament's
    # build. UNVERIFIED by Gradle (Gradle never runs on this VM).
    set_source_files_properties(xr_filament.cpp PROPERTIES
        COMPILE_OPTIONS -fno-rtti)
    # The Filament include dir first, then the shim: if a later
    # Filament release ships bluevk/BlueVK.h, the real header wins
    # and the shim (filament-shim/bluevk/BlueVK.h) can be deleted.
    target_include_directories(quest_xr PRIVATE
        "${FILAMENT_NATIVE_DIR}/filament/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/filament-shim")
    foreach(filament_lib filament backend bluevk utils filabridge filaflat)
        add_library(filament_${filament_lib} STATIC IMPORTED)
        set_target_properties(filament_${filament_lib} PROPERTIES
            IMPORTED_LOCATION
            "${FILAMENT_NATIVE_DIR}/filament/lib/${ANDROID_ABI}/lib${filament_lib}.a")
    endforeach()
    if(LPQUEST_HAVE_FILAMENT_JNI)
        target_compile_definitions(quest_xr PRIVATE LINKPOINT_QUEST_HAVE_FILAMENT_JNI)
        add_library(filament_jni SHARED IMPORTED)
        set_target_properties(filament_jni PROPERTIES
            IMPORTED_LOCATION
            "${FILAMENT_JNI_DIR}/jni/${ANDROID_ABI}/libfilament-jni.so")
        # libfilament-jni.so FIRST on the link line: its
        # Engine::Builder::build + Engine::destroy(Engine*) must
        # win over the static libfilament.a — archive members are
        # pulled only for symbols still undefined when the
        # archive is reached, so a later libfilament-jni.so
        # would never be consulted for Builder::build. The
        # VulkanPlatform subclass still links libbackend.a (its
        # vtable is not exported from the JNI .so); the platform
        # is only ever touched through virtual calls by the
        # JNI-copy Engine, and its methods touch no Filament
        # singletons.
        target_link_libraries(quest_xr
            filament_jni
            filament_filament filament_backend filament_bluevk
            filament_utils filament_filabridge filament_filaflat)
    else()
        target_link_libraries(quest_xr
            filament_filament filament_backend filament_bluevk
            filament_utils filament_filabridge filament_filaflat)
    endif()
endif()
