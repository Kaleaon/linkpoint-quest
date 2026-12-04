# Native OpenXR loader probe — what landed (Dec 3, 2026)

The last M1 step: a real native probe. The activity no longer
guesses whether a runtime exists — it asks the OpenXR loader.

## Layout

```
app/src/main/cpp/
    xr_probe.h          ProbeResult + probe_openxr_runtime() (lpquest)
    xr_probe.cpp        real probe (HAVE_OPENXR) / honest stub
    xr_probe_jni.cpp    JNI entry point -> String[7] wire format
    CMakeLists.txt      libquest_xr (Gradle externalNativeBuild)
app/src/main/kotlin/app/linkpoint/quest/xr/
    NativeXrProbe.kt    XrLoaderFacts, XrLoaderBridge, parseNativeProbe,
                        NativeXrProbe (trunk XrRuntimeProbe)
    JniXrLoaderBridge.kt JNI bridge + tryCreate() (loader-missing degrade)
    AndroidQuestProbe.kt facts now arrive as suppliers, read from the
                        one native probe call
tools/
    xr_probe_host_test.cpp host C++ test (stub + real, no runtime)
```

## How the probe works

One native call per run (`QuestVrSession` caches it; the suppliers
in `AndroidQuestProbe` read the facts that call produced):

1. `xrEnumerateInstanceExtensionProperties` (no instance needed)
   lists the instance extensions. A failed enumeration leaves
   `extensions_known = false` — "unknown", never "absent" — so a
   missing enumeration can never misreport the eye-gaze extension
   as absent.
2. `xrCreateInstance` ("Linkpoint Quest" / "linkpoint-base") learns
   the runtime. `XR_ERROR_RUNTIME_UNAVAILABLE` /
   `XR_ERROR_RUNTIME_FAILURE` map to Absent; any other failure maps
   to the native Error kind, which the Kotlin side reports as
   `Absent` carrying the real reason and the real `XrResult` code
   (the trunk contract has no error variant; the code is kept).
3. `xrGetSystem` (HMD form factor) + `xrGetSystemProperties` /
   `xrGetInstanceProperties` read the system name and runtime name.

The eye-tracking permission is NOT a native fact: the activity
reads it with `Context.checkSelfPermission(
com.oculus.permission.EYE_TRACKING)` at probe time and the probe
captures it next to the native facts. The manifest declares the
feature optional (`oculus.software.eye_tracking`,
`android:required="false"`) so Quest 2/3/3S still install, and the
permission as a runtime permission. The OS prompt itself is an M3
item.

## The JNI wire format

`nativeProbeRaw()` returns a `String[7]` (see
`xr_probe_jni.cpp`): kind, runtimeName, systemName,
extensionsCsv, extensionsKnown ("1"/"0"), reason, xrResult
(decimal, "" when none). `parseNativeProbe` (pure Kotlin,
harness-tested) never throws: a malformed array, an unknown kind,
or a garbage result code degrades to loader-missing facts.

If `libquest_xr.so` is absent, `JniXrLoaderBridge.tryCreate()`
returns `LoaderMissingXrBridge` and the session reports
NO_RUNTIME with an honest reason — the activity never crashes on
load. A missing native entry point at call time degrades the same
way.

## Build pin

- OpenXR SDK **1.1.65** (Khronos `OpenXR-SDK-Source`
  release-1.1.65): headers + Android loader AAR at
  `org.khronos.openxr:openxr_loader_for_android:1.1.65` (see
  `gradle/libs.versions.toml`, `docs/SEAM.md`). The Gradle build
  links the AAR's prefab `OpenXR::openxr_loader`; without the SDK
  the CMake step builds the honest stub. Never bump the pin
  without re-running the NDK compile check in
  `hidden_files/verify.sh`.

## Verification (Dec 3, 2026, Linux development VM)

- `tools/ProbeHarness.kt`: **81 checks, 0 failures** — the JNI
  wire parsing (all kinds, malformed arrays, garbage codes),
  the `NativeXrProbe` mapping onto the trunk contract
  (Present / Absent-with-real-code / LoaderMissing, error →
  Absent-with-code), the extension-known/unknown distinction,
  the permission passthrough, and the one-native-call rule
  through `QuestVrSession` (bridge called exactly once, report
  PRESENT on a Quest Pro fact set).
- NDK `aarch64-linux-android35-clang++`: `xr_probe.cpp` +
  `xr_probe_jni.cpp` compile clean for arm64, real
  (`LINKPOINT_QUEST_HAVE_OPENXR`) and stub builds.
- `tools/xr_probe_host_test.cpp`: stub build 5/5 (honest
  Absent, no invented code); real build 4/4 against the stock
  OpenXR loader 1.1.53 shipped with Blender on this VM — the
  loader finds no runtime manifest, `xrCreateInstance` fails
  with the real code `-51` (`XR_ERROR_RUNTIME_UNAVAILABLE`),
  mapped to Absent. The loader's own stderr noise about the
  missing runtime manifest is expected on a machine with no
  runtime.
- **UNVERIFIED-ON-DEVICE:** nothing here has run on a Quest.
  The real probe path (instance creation, extension enumeration
  on Horizon OS, the permission read) is a first-run-on-hardware
  item. Gradle files are written, not built.
