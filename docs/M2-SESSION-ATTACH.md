# Native session attach — what landed (Dec 3, 2026)

The second M2 step: the native OpenXR session. The activity no
longer only probes for a runtime — the "Enter VR" button attaches
a real session (instance + Vulkan + `xrCreateSession`) and begins
it on `PRIMARY_STEREO`. Nothing renders yet: the swapchain and the
frame loop are the next M2 steps.

## Layout

```
app/src/main/cpp/
    xr_session.h        AttachResult / SessionCallResult + attach/begin/end/detach
    xr_session.cpp      real attach (HAVE_OPENXR) / honest stub
    xr_session_jni.cpp  JNI entry points -> String[7] attach / String[4] calls
    CMakeLists.txt      libquest_xr gains the two files; links `vulkan` (real build only)
app/src/main/kotlin/app/linkpoint/quest/xr/
    NativeXrSession.kt  XrSessionAttachFacts, XrSessionBridge, parseNativeAttach,
                        parseNativeSessionCall, NativeXrSession (last facts + flags)
    JniXrSessionBridge.kt JNI bridge + tryCreate() (loader-missing degrade)
    QuestVrSession.kt   attach/begin/end wiring behind the trunk graph
app/src/main/kotlin/app/linkpoint/quest/
    QuestVrActivity.kt  "Enter VR" / "Exit VR" button + session status line
tools/
    xr_session_host_test.cpp host C++ test (stub + real, no runtime)
```

## How the attach works

One native session at a time, held in a static `SessionState`
(`xr_session.cpp`): a second attach without a detach is an error,
never a second instance, never a leak. Every failure path destroys
what was already created, in reverse order, before returning.

1. `xrEnumerateInstanceExtensionProperties` — `XR_KHR_vulkan_enable2`
   must be offered; without it there is no Vulkan binding to attach.
2. `xrCreateInstance` with the Vulkan extension plus the capture
   extensions the runtime offered — eye gaze
   (`XR_EXT_eye_gaze_interaction`), hand tracking
   (`XR_EXT_hand_tracking`), body tracking (`XR_FB_body_tracking`),
   enabled only when enumerated (M3 capture seams,
   docs/M3-CAPTURE.md: `select_capture_extensions` picks them from
   the enumerated list in pinned order; a missing one never fails
   the attach). `RUNTIME_UNAVAILABLE` / `RUNTIME_FAILURE` map to
   Absent; any other failure is Error with the real code.
3. `xrGetSystem` (HMD) + system/runtime names, same as the probe,
   plus the capture support flags: `XrSystemProperties` with the
   property structs chained only for the enabled extensions
   (`supportsEyeGazeInteraction` / `supportsHandTracking` /
   `supportsBodyTracking`). The query is best-effort — if it
   fails, the capture facts stay unreported and the attach still
   proceeds.
4. The enable2 entry points via `xrGetInstanceProcAddr`
   (`xrGetVulkanGraphicsRequirementsKHR`, `xrCreateVulkanInstanceKHR`,
   `xrGetVulkanGraphicsDeviceKHR`, `xrCreateVulkanDeviceKHR`,
   `xrGetVulkanInstanceExtensionsKHR`,
   `xrGetVulkanDeviceExtensionsKHR`) — the loader does not export
   extension functions directly.
5. `xrGetVulkanGraphicsRequirementsKHR` — this shell speaks Vulkan
   1.1; the runtime's `[min, max]` range must include it.
6. `xrCreateVulkanInstanceKHR` with the runtime's required instance
   extensions appended (queried via
   `xrGetVulkanInstanceExtensionsKHR`). The shell asks for no
   extensions of its own — no surface, no validation layers.
7. `xrGetVulkanGraphicsDeviceKHR` + first queue family with
   `VK_QUEUE_GRAPHICS_BIT`.
8. `xrCreateVulkanDeviceKHR` with the runtime's required device
   extensions appended.
9. `xrCreateSession` with `XrGraphicsBindingVulkanKHR` (instance,
   physical device, device, queue family, queue 0).

Begin binds `XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO`. Detach
ends the session first if begun, then destroys session / Vulkan
device / Vulkan instance / OpenXR instance in reverse order.

## The JNI wire format

`nativeAttachRaw()` returns a `String[7]` (see
`xr_session_jni.cpp`): kind, runtimeName, systemName, reason,
xrResult (decimal, "" when no OpenXR call produced one), vkResult
(decimal, "" when no Vulkan call produced one), viewConfig
(`PRIMARY_STEREO` when attached). `nativeBeginRaw()` /
`nativeEndRaw()` / `nativeDetachRaw()` return a `String[4]`: kind
(`OK` / `ERROR`), reason, xrResult, vkResult. `parseNativeAttach`
/ `parseNativeSessionCall` (pure Kotlin, harness-tested) never
throw: a malformed array degrades to loader-missing / a failed
call, never a crash and never an invented code. A failure that is
this code's own check (no graphics queue family, Vulkan 1.1
outside the runtime's range, a missing extension or entry point)
carries no code at all.

If `libquest_xr.so` is absent, `JniXrSessionBridge.tryCreate()`
returns `LoaderMissingXrSessionBridge` and the attach reports
loader-missing — the activity never crashes on load.

## The trunk graph stays authoritative

`QuestVrSession` wires the attach behind the vendored trunk
`XrSessionController` (never edited — SEAM.md rule 1):

- `attachNativeSession()` requires READY; a failure leaves READY
  with the reason in `lastAttach`, so the user can retry.
- `beginSession()` requires an attached native session when one
  is wired and runs the native begin first — a native begin
  failure throws `IllegalStateException` and the state stays
  READY, so SESSION_RUNNING never claims a session the runtime
  did not begin. Without a native session wired (harness / flat
  path) it is the trunk transition only, unchanged.
- `endSession()` ends the native session first (failure throws,
  state stays SESSION_RUNNING), then the trunk transition, then
  the native detach. A detach failure after a clean end is
  recorded in `lastSessionCall`, not hidden; the activity reports
  it and the session can retry with `detachNativeSession()`.
- `reset()` clears the recorded attach/call facts.

The probe's instance and the session's instance are separate:
the probe creates and destroys its own instance per probe call;
the attach creates a fresh one. That is the standard flow, not a
leak — each is destroyed by its owner.

## Verification (Dec 3, 2026, Linux development VM)

- `tools/ProbeHarness.kt`: attach checks — the wire parsing (all
  kinds, malformed arrays, garbage codes), the
  `NativeXrSession` mapping (attached/begun flags, loader-missing
  bridge), and the `QuestVrSession` ordering (attach requires
  READY, begin without attach throws, begin after a failed native
  begin stays READY, end detaches, reset clears the facts).
- NDK `aarch64-linux-android35-clang++`: `xr_session.cpp` +
  `xr_session_jni.cpp` compile clean for arm64, real
  (`LINKPOINT_QUEST_HAVE_OPENXR`) and stub builds.
- `tools/xr_session_host_test.cpp`: stub build (honest
  LoaderMissing, exact reason, no invented codes; begin/end are
  errors; detach succeeds; re-attach answers the same kind) +
  real build against the stock OpenXR loader (no runtime: attach
  is Absent with the real code, begin/end are errors, detach
  succeeds). The loader's own stderr noise about the missing
  runtime manifest is expected on a machine with no runtime.
- **UNVERIFIED-ON-DEVICE:** nothing here has run on a Quest.
  The real attach path (instance creation with the Vulkan
  extension on Horizon OS, the enable2 Vulkan calls, session
  creation against the Meta runtime) is a first-run-on-hardware
  item. Gradle files are written, not built.
