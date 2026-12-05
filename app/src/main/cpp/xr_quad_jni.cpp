// xr_quad_jni.cpp — JNI bridge for the native OpenXR quad-layer swapchain.
//
// Four entry points on JniXrQuadBridge:
//
//   nativeCreateRaw(width, height) -> String[7]:
//     [0] kind:        "CREATED" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" when none)
//     [2] xrResult     (decimal XrResult code, "" when no OpenXR call produced one)
//     [3] width        (decimal pixels, 0 when not created)
//     [4] height       (decimal pixels, 0 when not created)
//     [5] format       (decimal XrSwapchain format, a VkFormat value, 0 when not created)
//     [6] imageCount   (decimal, 0 when not created)
//
//   nativeAcquireFilledImageRaw() -> String[5]:
//     [0] kind:        "OK" | "ERROR"
//     [1] reason       ("" on success)
//     [2] imageIndex   (decimal, "" when the acquire / fill failed)
//     [3] xrResult     (decimal, "" when none)
//     [4] vkResult     (decimal VkResult code, "" when no Vulkan call produced one)
//
//   nativeAcquireFilledImageWithPixelsRaw(byte[]) -> String[5]:
//     the same shape — the acquire / fill / release cycle with the
//     caller's RGBA8 pixels (width × height × 4, top row first —
//     the live login form's, M4 step 4) instead of the placeholder.
//     A null array or a buffer of the wrong size is an ERROR with
//     a reason, never a crash and never a torn upload.
//
//   nativeDestroyRaw() -> String[5]: same shape, imageIndex always
//   "" (only acquire reports an index).
//
//   nativeSwapchainHandleRaw() -> long: the raw `XrSwapchain` handle
//   for the created quad swapchain, or 0 when there is none (not
//   created). 0 is `XR_NULL_HANDLE`, so it is the honest "no handle"
//   value, never a real swapchain. The Kotlin side owns no lifetime
//   here — the runtime owns the swapchain. The handle is only for
//   the frame loop's `endFrame` quad layer (docs/M2-VR-PANELS.md).
//
// The Kotlin side (JniXrQuadBridge / parseNativeQuad /
// parseNativeQuadCall) parses these and treats a malformed array
// as loader-missing / error, never a crash. This file has no
// OpenXR dependency itself — xr_quad.h decides at build time
// whether the real quad swapchain or the honest stub answer. It
// must never throw across the JNI boundary: every failure path
// returns a well-formed array.
#include <jni.h>

#include <string>

#include "xr_quad.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* quad_kind_name(lpquest::QuadKind kind) {
    switch (kind) {
        case lpquest::QuadKind::kCreated: return "CREATED";
        case lpquest::QuadKind::kAbsent: return "ABSENT";
        case lpquest::QuadKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::QuadKind::kError: return "ERROR";
    }
    return "ERROR";
}

std::string code_string(bool has_code, int32_t code) {
    return has_code ? std::to_string(code) : "";
}

jobjectArray new_string_array(JNIEnv* env, int size) {
    return env->NewObjectArray(
        size, env->FindClass("java/lang/String"), env->NewStringUTF(""));
}

bool fill_string_array(JNIEnv* env, jobjectArray out,
                       const std::string* fields, int size) {
    if (out == nullptr) return false;
    for (int i = 0; i < size; ++i) {
        jstring value = to_jstring(env, fields[i]);
        if (value == nullptr) return false;
        env->SetObjectArrayElement(out, i, value);
        env->DeleteLocalRef(value);
    }
    return true;
}

jobjectArray call_result_array(JNIEnv* env,
                               const lpquest::QuadCallResult& result) {
    const std::string fields[5] = {
        result.kind == lpquest::QuadKind::kCreated ? "OK" : "ERROR",
        result.reason,
        result.image_index >= 0 ? std::to_string(result.image_index) : "",
        code_string(result.has_xr_result, result.xr_result),
        code_string(result.has_vk_result, result.vk_result),
    };
    jobjectArray out = new_string_array(env, 5);
    if (!fill_string_array(env, out, fields, 5)) return nullptr;
    return out;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrQuadBridge_nativeCreateRaw(
    JNIEnv* env, jobject /* this */, jint width, jint height) {
    const lpquest::QuadResult result = lpquest::create_xr_quad_swapchain(
        static_cast<uint32_t>(width), static_cast<uint32_t>(height));

    const std::string fields[7] = {
        quad_kind_name(result.kind),
        result.reason,
        code_string(result.has_xr_result, result.xr_result),
        std::to_string(result.view.width),
        std::to_string(result.view.height),
        std::to_string(result.view.format),
        std::to_string(result.view.image_count),
    };
    jobjectArray out = new_string_array(env, 7);
    if (!fill_string_array(env, out, fields, 7)) return nullptr;
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrQuadBridge_nativeDestroyRaw(
    JNIEnv* env, jobject /* this */) {
    return call_result_array(env, lpquest::destroy_xr_quad_swapchain());
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrQuadBridge_nativeAcquireFilledImageRaw(
    JNIEnv* env, jobject /* this */) {
    return call_result_array(env,
                             lpquest::acquire_fill_release_quad_image());
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrQuadBridge_nativeAcquireFilledImageWithPixelsRaw(
    JNIEnv* env, jobject /* this */, jbyteArray pixels) {
    if (pixels == nullptr) {
        lpquest::QuadCallResult err;
        err.kind = lpquest::QuadKind::kError;
        err.reason = "No panel pixels supplied — a null pixel buffer";
        return call_result_array(env, err);
    }
    const jsize length = env->GetArrayLength(pixels);
    jbyte* data = env->GetByteArrayElements(pixels, nullptr);
    if (data == nullptr) {
        lpquest::QuadCallResult err;
        err.kind = lpquest::QuadKind::kError;
        err.reason = "Could not access the panel pixel buffer";
        return call_result_array(env, err);
    }
    const lpquest::QuadCallResult result =
        lpquest::acquire_fill_release_quad_image_with_pixels(
            reinterpret_cast<const uint8_t*>(data),
            static_cast<size_t>(length));
    // JNI_ABORT: the pixels are read-only here — the copy back is
    // skipped, so a 2 MB round-trip costs nothing extra.
    env->ReleaseByteArrayElements(pixels, data, JNI_ABORT);
    return call_result_array(env, result);
}

extern "C" JNIEXPORT jlong JNICALL
Java_app_linkpoint_quest_xr_JniXrQuadBridge_nativeSwapchainHandleRaw(
    JNIEnv* env, jobject /* this */) {
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    const lpquest::XrQuadSwapchainHandle handle =
        lpquest::xr_quad_swapchain_handle();
    if (!handle.ok) return 0;
    return static_cast<jlong>(
        reinterpret_cast<uintptr_t>(handle.handle));
#else
    (void)env;
    return 0;
#endif
}
