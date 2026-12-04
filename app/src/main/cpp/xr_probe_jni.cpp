// xr_probe_jni.cpp — JNI bridge for the native OpenXR probe.
//
// One entry point: Java_app_linkpoint_quest_xr_JniXrLoaderBridge_
// nativeProbeRaw, returning a String[7]:
//
//   [0] kind:          "PRESENT" | "ABSENT" | "LOADER_MISSING" | "ERROR"
//   [1] runtimeName    ("" when none)
//   [2] systemName     ("" when none)
//   [3] extensionsCsv  (comma-separated instance extension names, "" when none)
//   [4] extensionsKnown ("1" when the list came from a real enumeration, "0" otherwise)
//   [5] reason         ("" when none)
//   [6] xrResult       (decimal XrResult code, "" when no native call produced one)
//
// The Kotlin side (JniXrLoaderBridge / parseNativeProbe) parses this
// and treats a malformed array as loader-missing, never a crash.
// This file has no OpenXR dependency itself — the probe header
// decides at build time whether the real loader or the honest stub
// answers. It must never throw across the JNI boundary: every
// failure path returns a well-formed array.
#include <jni.h>

#include <string>

#include "xr_probe.h"

namespace {

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

const char* kind_name(lpquest::ProbeKind kind) {
    switch (kind) {
        case lpquest::ProbeKind::kPresent: return "PRESENT";
        case lpquest::ProbeKind::kAbsent: return "ABSENT";
        case lpquest::ProbeKind::kLoaderMissing: return "LOADER_MISSING";
        case lpquest::ProbeKind::kError: return "ERROR";
    }
    return "ERROR";
}

}  // namespace

extern "C" JNIEXPORT jobjectArray JNICALL
Java_app_linkpoint_quest_xr_JniXrLoaderBridge_nativeProbeRaw(
    JNIEnv* env, jobject /* this */) {
    const lpquest::ProbeResult result = lpquest::probe_openxr_runtime();

    std::string extensions_csv;
    for (size_t i = 0; i < result.extensions.size(); ++i) {
        if (i > 0) extensions_csv += ",";
        extensions_csv += result.extensions[i];
    }

    const std::string xr_result =
        result.has_xr_result ? std::to_string(result.xr_result) : "";

    const std::string fields[7] = {
        kind_name(result.kind),
        result.runtime_name,
        result.system_name,
        extensions_csv,
        result.extensions_known ? "1" : "0",
        result.reason,
        xr_result,
    };

    jobjectArray out = env->NewObjectArray(
        7, env->FindClass("java/lang/String"), env->NewStringUTF(""));
    if (out == nullptr) return nullptr;  // OOM: the JVM throws instead
    for (int i = 0; i < 7; ++i) {
        jstring value = to_jstring(env, fields[i]);
        if (value == nullptr) return nullptr;
        env->SetObjectArrayElement(out, i, value);
        env->DeleteLocalRef(value);
    }
    return out;
}
