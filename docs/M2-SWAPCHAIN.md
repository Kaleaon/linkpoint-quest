# Swapchains — what landed (Dec 3, 2026)

The third M2 step: the native OpenXR swapchains. The activity's
"Enter VR" button now attaches the session, creates one swapchain
per `PRIMARY_STEREO` view, and only then begins the session — so
the frame loop (the next M2 step) has images to render into, and
the stereo frame driver has its acquire / wait / release hook
around each eye's render. Nothing renders yet: the frame loop and
the Filament renderer are the next M2 steps.

## Layout

```
app/src/main/cpp/
    xr_swapchain.h      SwapchainResult / SwapchainCallResult + create/acquire/wait/release/destroy
    xr_swapchain.cpp    real create (HAVE_OPENXR) / honest stub
    xr_swapchain_jni.cpp  JNI entry points -> String[4 + 4 * viewCount] create / String[4] calls
    xr_session.h        xr_session_handles() accessor (real build only)
    xr_session.cpp      implements the accessor; cleanup destroys swapchains first
    CMakeLists.txt      libquest_xr gains the two files
app/src/main/kotlin/app/linkpoint/quest/xr/
    NativeXrSwapchain.kt  XrSwapchainFacts / XrSwapchainView, XrSwapchainBridge,
                        parseNativeSwapchains / parseNativeSwapchainCall,
                        NativeXrSwapchain, SwapchainEyeImagesAdapter
    JniXrSwapchainBridge.kt JNI bridge + tryCreate() (loader-missing degrade)
    StereoFrame.kt      SwapchainEyeImages hook on renderFrame (acquire -> render -> release per eye)
    QuestVrSession.kt   createSwapchains / destroySwapchains wiring behind the trunk graph
app/src/main/kotlin/app/linkpoint/quest/
    QuestVrActivity.kt  "Enter VR" now does attach -> create swapchains -> begin; status line
                        shows the swapchain size + format while running
tools/
    xr_swapchain_host_test.cpp host C++ test (stub + real, no runtime)
```

## How the create works

One swapchain set at a time, held in a static `SwapchainState`
(`xr_swapchain.cpp`): a second create without a destroy is an
error, never a second set. Every failure path destroys what was
already created, in reverse order, before returning. The
swapchains borrow the session from the session module
(`xr_session_handles()` — instance + system + session, all null
when nothing is attached); the session module keeps owning the
lifetime, and its cleanup destroys the swapchains first, so a
live swapchain can never outlive its session.

1. The session must be attached — otherwise Error ("No OpenXR
   session attached — attach first"), an own-check failure with no
   code.
2. `xrEnumerateViewConfigurationViews` (`PRIMARY_STEREO`) — the
   recommended width / height / sample count per view. The view
   count is whatever the runtime reports (stereo is 2); never
   hardcoded. A runtime that died between attach and create
   (`RUNTIME_UNAVAILABLE` / `RUNTIME_FAILURE`) maps to Absent,
   the same mapping the attach uses.
3. `xrEnumerateSwapchainFormats` — the format is picked from the
   runtime's list: `VK_FORMAT_R8G8B8A8_SRGB` first, then
   `VK_FORMAT_B8G8R8A8_SRGB`, then the runtime's first offer.
   Never invented.
4. One `xrCreateSwapchain` per view at the runtime's recommended
   size and sample count, `XR_SWAPCHAIN_USAGE_COLOR_ATTACHMENT_BIT`
   only (the renderer draws into these images; nothing here
   samples them), one face, one array layer, one mip level.
5. `xrEnumerateSwapchainImages` per swapchain as
   `XrSwapchainImageVulkanKHR` — the `VkImage` handles stay native
   (Kotlin sees counts and acquire indices, never a raw handle);
   the Filament renderer step imports them.

## Acquire / wait / release

- `acquire` takes the next image for one view
  (`xrAcquireSwapchainImage`) and records it; acquiring the same
  view again before releasing is an error (the runtime would
  answer `CALL_ORDER_INVALID` — this code catches it first).
- `wait` waits for the acquired image to be available to render
  into (`xrWaitSwapchainImage`, bounded 1 s timeout — a stuck
  runtime must not stall the frame loop forever). A timeout is an
  error with the real `XR_TIMEOUT_EXPIRED` code, and the image
  stays acquired: the caller still releases it.
- `release` returns the image to the runtime
  (`xrReleaseSwapchainImage`) and clears the record.
- `destroy` destroys every swapchain even if one destroy fails
  (the first failure is reported with its real code, not hidden)
  and clears the local state either way. Destroy with nothing
  created succeeds — nothing to do, not an error.

## The JNI wire format

`nativeCreateRaw()` returns a `String[4 + 4 * viewCount]` (see
`xr_swapchain_jni.cpp`): kind, reason, xrResult (decimal, "" when
no OpenXR call produced one), viewCount, then per view width /
height / format (decimal `VkFormat` value) / imageCount.
`nativeAcquireRaw(viewIndex)` / `nativeWaitRaw(viewIndex)` /
`nativeReleaseRaw(viewIndex)` / `nativeDestroyRaw()` return a
`String[4]`: kind (`OK` / `ERROR`), reason, imageIndex (decimal,
only acquire reports one, "" otherwise), xrResult.
`parseNativeSwapchains` / `parseNativeSwapchainCall` (pure Kotlin,
harness-tested) never throw: a malformed array degrades to
loader-missing / a failed call, never a crash and never an
invented swapchain. A failure that is this code's own check (no
session attached, no usable format, a view index out of range, an
image already acquired) carries no code at all.

If `libquest_xr.so` is absent, `JniXrSwapchainBridge.tryCreate()`
returns `LoaderMissingXrSwapchainBridge` and the create reports
loader-missing — the activity never crashes on load.

## The driver hook

`StereoFrameDriver.renderFrame(frame, renderer, swapchain)` takes
an optional `SwapchainEyeImages`: with one, each eye is acquired
before its render and released after (in a `finally`, so a
renderer throw still releases the image it acquired). An acquire
failure fails the frame the same way a renderer throw does
(`framesFailed++`, rethrown). Without one, the render path is
unchanged (the harness path). `SwapchainEyeImagesAdapter` adapts
`NativeXrSwapchain` to the hook: view 0 is LEFT, view 1 is RIGHT
(the OpenXR `PRIMARY_STEREO` view order, derived from the eye,
never from a caller's number), acquire + wait per eye, and a
failed wait releases the image it acquired so the view's next
acquire is not wedged.

## The trunk graph stays authoritative

`QuestVrSession` wires the swapchains behind the vendored trunk
`XrSessionController` (never edited — SEAM.md rule 1):

- `createSwapchains()` requires READY (after the attach, before
  the begin). A failed create detaches the native session, so the
  state stays READY and Enter VR retries cleanly from scratch;
  the failure lands in `lastSwapchain`.
- `endSession()` ends the native session first, then destroys the
  swapchains (a destroy failure after a clean end is recorded in
  `lastSwapchainCall`, not hidden, and does not stop the end —
  the native session cleanup destroys any swapchains still
  standing), then the trunk transition, then the native detach.
- `reset()` clears the recorded swapchain facts.

## Verification (Dec 3, 2026, Linux development VM)

- `tools/ProbeHarness.kt`: 147 checks, 0 failures (was 122; +25
  swapchain) — the wire parsing (created two views, absent keeps
  the real code, malformed / count-mismatch / garbage numbers
  degrade to loader-missing, unknown kind is an error, garbage
  codes are null not invented), the `NativeXrSwapchain` mapping
  (created flag + views, failed create clears, loader-missing
  bridge), the adapter (eyes map to views 0/1 with a wait each,
  a wait failure releases and throws), the driver hook (LEFT then
  RIGHT acquire-render-release in order, an acquire failure fails
  the frame, a renderer throw still releases), and the
  `QuestVrSession` ordering (create requires READY, the full
  attach-create-begin-end-destroy flow, a failed create detaches
  and stays READY with a clean retry, unwired is loader-missing).
- NDK `aarch64-linux-android35-clang++`: `xr_swapchain.cpp` +
  `xr_swapchain_jni.cpp` compile clean for arm64, real
  (`LINKPOINT_QUEST_HAVE_OPENXR`) and stub builds; the session
  host test now links `xr_swapchain.cpp` too (the session cleanup
  calls `destroy_xr_swapchains()`).
- `tools/xr_swapchain_host_test.cpp`: stub build (honest
  LoaderMissing, exact reason, no invented codes; acquire/wait/
  release are errors; destroy succeeds; re-create answers the
  same kind) 15/15 + real build against the stock OpenXR loader
  (no runtime: the attach fails, so the create is Error "No
  OpenXR session attached — attach first" with no invented code;
  acquire/wait/release are errors; destroy succeeds) 16/16. The
  loader's own stderr noise about the missing runtime manifest is
  expected on a machine with no runtime.
- **UNVERIFIED-ON-DEVICE:** nothing here has run on a Quest.
  The created path (view enumeration, format pick, image
  enumeration, acquire/wait/release against the Meta runtime) is
  a first-run-on-hardware item. Gradle files are written, not
  built.
