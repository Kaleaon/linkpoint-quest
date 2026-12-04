// xr_copy_jni.cpp — JNI bridge for the native copy.
//
// One entry point on JniXrCopyBridge:
//
//   nativeCopyRaw(viewIndex, imageIndex, pixels, width, height,
//                 dstFormat) -> String[3]:
//     [0] kind:     "COPIED" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//     [1] reason    ("" on success)
//     [2] vkResult  (decimal VkResult code, "" when no Vulkan call
//                    produced one)
//
// `pixels` must be a direct ByteBuffer holding width * height * 4
// RGBA8 bytes (the Filament read-back order); a non-direct buffer,
// or one too small for the extent, is an error, never a crash.
// The Kotlin side (JniXrCopyBridge / parseNativeCopy) parses this
// and treats a malformed array as loader-missing, never a crash.
// This file has no OpenXR dependency itself — xr_copy.h decides at
// build time whether the real copy or the honest stub answer. It
// must never throw across the JNI boundary: every failure path
// returns a well-formed array.
#include <jni.h>

#include <cstdint>
#include <string>

#include "xr_copy.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* copy_kind_name(lpquest::CopyKind kind) {
    switch (kind) {
        case lpquest::CopyKind::kCopied: return "COPIED";
        case lpquest::CopyKind::kAbsent: return "ABSENT";
        case lpquest::CopyKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::CopyKind::kError: return "ERROR";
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

jobjectArray copy_result_array(JNIEnv* env,
                               const lpquest::CopyResult& result) {
    const std::string fields[3] = {
        copy_kind_name(result.kind),
        result.reason,
        code_string(result.has_vk_result, result.vk_result),
    };
    jobjectArray out = new_string_array(env, 3);
    if (!fill_string_array(env, out, fields, 3)) return nullptr;
    return out;
}

jobjectArray error_array(JNIEnv* env, const std::string& reason) {
    lpquest::CopyResult result;
    result.kind = lpquest::CopyKind::kError;
    result.reason = reason;
    return copy_result_array(env, result);
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrCopyBridge_nativeCopyRaw(
    JNIEnv* env, jobject /* this */, jint view_index, jint image_index,
    jobject pixels, jint width, jint height, jlong dst_format) {
    if (view_index < 0 || image_index < 0) {
        return error_array(env, "Copy view / image index must not be negative");
    }
    if (width <= 0 || height <= 0) {
        return error_array(env, "Copy extent must be non-empty");
    }
    void* address = env->GetDirectBufferAddress(pixels);
    if (address == nullptr) {
        return error_array(
            env, "Copy pixels must be a direct ByteBuffer — readPixels "
                 "delivers one, anything else is a caller bug");
    }
    const jlong capacity = env->GetDirectBufferCapacity(pixels);
    const int64_t needed =
        static_cast<int64_t>(width) * static_cast<int64_t>(height) * 4;
    if (capacity < needed) {
        return error_array(
            env, "Copy pixels buffer is too small for the extent "
                 "(needs " +
                     std::to_string(needed) + " bytes, has " +
                     std::to_string(capacity) + ")");
    }
    const lpquest::CopyResult result =
        lpquest::copy_rgba_to_swapchain_image(
            static_cast<uint32_t>(view_index),
            static_cast<uint32_t>(image_index),
            static_cast<const uint8_t*>(address),
            static_cast<uint32_t>(width), static_cast<uint32_t>(height),
            static_cast<int64_t>(dst_format));
    return copy_result_array(env, result);
}
