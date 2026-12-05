// xr_swapchain_jni.cpp — JNI bridge for the native OpenXR swapchains.
//
// Six entry points on JniXrSwapchainBridge:
//
//   nativeCreateRaw()  -> String[4 + 4 * viewCount]:
//     [0] kind:        "CREATED" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason       ("" when none)
//     [2] xrResult     (decimal XrResult code, "" when no OpenXR call produced one)
//     [3] viewCount    (decimal; 0 when not created)
//     then per view, four fields:
//     [4 + 4*i + 0] width       (decimal pixels)
//     [4 + 4*i + 1] height      (decimal pixels)
//     [4 + 4*i + 2] format      (decimal XrSwapchain format, a VkFormat value)
//     [4 + 4*i + 3] imageCount  (decimal)
//
//   nativeAcquireRaw(viewIndex) -> String[4]:
//     [0] kind:        "OK" | "ERROR"
//     [1] reason       ("" on success)
//     [2] imageIndex   (decimal, "" when the acquire failed)
//     [3] xrResult     (decimal, "" when none)
//
//   nativeWaitRaw(viewIndex) / nativeReleaseRaw(viewIndex) /
//   nativeDestroyRaw() -> String[4]: same shape, imageIndex always
//   "" (only acquire reports an index).
//
//   nativeImageHandleRaw(viewIndex, imageIndex) -> long: the raw
//   VkImage handle for one enumerated swapchain image, or 0 when
//   there is none (no swapchains created, or the view / image
//   index is out of range, or the runtime reported a null image).
//   0 is VK_NULL_HANDLE, so it is the honest "no handle" value,
//   never a real image. The Kotlin side owns no lifetime here —
//   the runtime owns the image; the handle is only for the
//   Filament renderer's native copy step (docs/M2-FILAMENT.md).
//
//   nativeSwapchainHandleRaw(viewIndex) -> long: the raw
//   XrSwapchain handle for one created view, or 0 when there is
//   none (no swapchains created, or the view index is out of
//   range). The handle is stable for the swapchain's lifetime;
//   the Kotlin side owns no lifetime here — the runtime owns the
//   swapchain. The handle is only for the zero-copy Engine step,
//   which hands it to Engine::createSwapChain as the platform's
//   nativeWindow token (docs/M2-ZEROCOPY-PART2.md).
//
// The Kotlin side (JniXrSwapchainBridge / parseNativeSwapchains /
// parseNativeSwapchainCall) parses these and treats a malformed
// array as loader-missing / error, never a crash. This file has no
// OpenXR dependency itself — xr_swapchain.h decides at build time
// whether the real swapchains or the honest stub answer. It must
// never throw across the JNI boundary: every failure path returns
// a well-formed array.
#include <jni.h>

#include <string>
#include <vector>

#include "xr_swapchain.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* swapchain_kind_name(lpquest::SwapchainKind kind) {
    switch (kind) {
        case lpquest::SwapchainKind::kCreated: return "CREATED";
        case lpquest::SwapchainKind::kAbsent: return "ABSENT";
        case lpquest::SwapchainKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::SwapchainKind::kError: return "ERROR";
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
                               const lpquest::SwapchainCallResult& result) {
    const std::string fields[4] = {
        result.kind == lpquest::SwapchainKind::kCreated ? "OK" : "ERROR",
        result.reason,
        result.image_index >= 0 ? std::to_string(result.image_index) : "",
        code_string(result.has_xr_result, result.xr_result),
    };
    jobjectArray out = new_string_array(env, 4);
    if (!fill_string_array(env, out, fields, 4)) return nullptr;
    return out;
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeCreateRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SwapchainResult result = lpquest::create_xr_swapchains();

    const int view_count = static_cast<int>(result.views.size());
    std::vector<std::string> fields;
    fields.reserve(4 + 4 * static_cast<size_t>(view_count));
    fields.push_back(swapchain_kind_name(result.kind));
    fields.push_back(result.reason);
    fields.push_back(code_string(result.has_xr_result, result.xr_result));
    fields.push_back(std::to_string(view_count));
    for (const lpquest::SwapchainView& view : result.views) {
        fields.push_back(std::to_string(view.width));
        fields.push_back(std::to_string(view.height));
        fields.push_back(std::to_string(view.format));
        fields.push_back(std::to_string(view.image_count));
    }
    jobjectArray out = new_string_array(env, static_cast<int>(fields.size()));
    if (!fill_string_array(env, out, fields.data(),
                           static_cast<int>(fields.size()))) {
        return nullptr;
    }
    return out;
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeAcquireRaw(
    JNIEnv* env, jobject /* this */, jint view_index) {
    const lpquest::SwapchainCallResult result =
        lpquest::acquire_xr_swapchain_image(static_cast<uint32_t>(view_index));
    return call_result_array(env, result);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeWaitRaw(
    JNIEnv* env, jobject /* this */, jint view_index) {
    const lpquest::SwapchainCallResult result =
        lpquest::wait_xr_swapchain_image(static_cast<uint32_t>(view_index));
    return call_result_array(env, result);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeReleaseRaw(
    JNIEnv* env, jobject /* this */, jint view_index) {
    const lpquest::SwapchainCallResult result =
        lpquest::release_xr_swapchain_image(static_cast<uint32_t>(view_index));
    return call_result_array(env, result);
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeDestroyRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::SwapchainCallResult result =
        lpquest::destroy_xr_swapchains();
    return call_result_array(env, result);
}

extern "C" JNIEXPORT jlong JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeImageHandleRaw(
    JNIEnv* /* env */, jobject /* this */, jint view_index,
    jint image_index) {
    if (view_index < 0 || image_index < 0) return 0;
    const lpquest::SwapchainImageHandle result =
        lpquest::xr_swapchain_image_handle(
            static_cast<uint32_t>(view_index),
            static_cast<uint32_t>(image_index));
    if (!result.ok) return 0;
    return static_cast<jlong>(result.handle);
}

extern "C" JNIEXPORT jlong JNICALL
Java_app_linkpoint_quest_xr_JniXrSwapchainBridge_nativeSwapchainHandleRaw(
    JNIEnv* /* env */, jobject /* this */, jint view_index) {
    if (view_index < 0) return 0;
#if defined(LINKPOINT_QUEST_HAVE_OPENXR)
    const lpquest::XrSwapchainHandle result =
        lpquest::xr_swapchain_handle(static_cast<uint32_t>(view_index));
    if (!result.ok) return 0;
    return reinterpret_cast<jlong>(result.handle);
#else
    (void)view_index;
    return 0;
#endif
}
