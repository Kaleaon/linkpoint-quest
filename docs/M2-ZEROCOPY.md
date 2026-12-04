# Session — M2 zero-copy, part 1: Filament on the XR session's Vulkan device (Dec 4, 2026)

Eighteenth work run of the `linkpoint-quest-work` job. Twelfth
M2 step (part 1 of the zero-copy path): the native Filament
Vulkan platform built on the attached XR session's device.
LANDED on main.

## How this run started

- No execution-risk flag on this run's first exec — the work
  proceeded per the standing pattern (flag absent ⇒ work;
  flag present ⇒ stop).
- Remote head at run start: `7db8bd84` (the M2 CrossedRegion
  auto re-enter landing, tree `c448f342`). That run had landed
  but was interrupted before writing its session note or
  updating STATE.md — this run verified the remote landing
  (local HEAD `62f21ab`, same tree) and wrote the missing
  record first (`hidden_files/session-2026-12-04-m2-region-crossing.md`
  + the STATE.md entry). Working tree clean. Disk 52 GB free,
  below the 55 GB floor — source-only work, no downloads.

## What landed

- `XrVulkanPlatform` (`app/src/main/cpp/xr_filament.h/.cpp`,
  real build only): a `filament::backend::VulkanPlatform`
  subclass built from the attached session's Vulkan handles
  (`xr_session_vulkan_handles()` — instance / physical device /
  device / graphics queue family, queue index 0, the session
  module's binding index) as a `VulkanSharedContext`. It maps
  Filament's swapchain calls onto the XR swapchains:
  `createSwapChain` takes the `XrSwapchain` handle as its
  nativeWindow token (mapped back to its view by comparing
  against `xr_swapchain_handle()`), and builds the bundle from
  the swapchain module's enumerated images (`xr_swapchain_image_handle`
  per index) — the runtime's format (already a `VkFormat`
  value), its extent, layerCount 1, depth null (Filament
  manages depth itself; the runtime provides color images
  only). `acquire` runs the swapchain module's acquire + 1 s
  bounded wait (a failed wait releases, exactly like
  `SwapchainEyeImagesAdapter`); the image is already waited on,
  so `imageReadySemaphore` stays null. `present` submits an
  empty batch on the session's queue waiting on the backend's
  `finishedDrawing` semaphore (the legal queue-side wait for a
  binary semaphore — it cannot be waited on from the host),
  then releases the image; a failed submit still releases but
  returns the real `VkResult`. `hasResized` is false, `recreate`
  is a no-op (the runtime's size never changes), `destroy`
  frees only the platform's record — never the `XrSwapchain`.
- Layout decision: `getCustomization()` clears
  `transitionSwapChainImageLayoutForPresent`. XR images are
  released to the runtime, never presented through WSI —
  Filament must NOT transition them to `PRESENT_SRC_KHR`. The
  render pass leaves them in `COLOR_ATTACHMENT_OPTIMAL`, which
  is the layout the native copy path already proved the runtime
  accepts at release (docs/M2-COPY.md). Whether the backend
  honours the flag for an external bundle is
  UNVERIFIED-ON-DEVICE.
- `VulkanSharedContext` + `Engine::Builder::platform()` /
  `.sharedContext()` are the Filament 1.81.0 API this lands on
  (read off the on-VM headers, `tools/filament/v1.81.0`):
  `Engine::create(Backend::VULKAN, platform, sharedContext)`.
  The platform + shared context live in module state and must
  outlive any Engine built on them — `xr_filament_platform()`
  / `xr_filament_shared_context()` expose them to the Engine
  step, which destroys its Engine before the platform is
  destroyed.
- Findings (read off the 1.81.0 headers on this VM):
  - The M2-FILAMENT.md finding stands in its narrow form —
    Filament 1.81.0 documents no Vulkan path for *importing* a
    runtime `VkImage` as a texture (`importTexture` is
    OpenGL/Metal only; `setExternalImage` takes an
    `AHardwareBuffer`). The zero-copy route does not import: it
    hands the runtime's swapchains to Filament as a custom
    `SwapChain` (`SwapChainBundle` + `acquire`/`present`
    overrides), which is the documented external-swapchain path.
  - Filament 1.81.0's released native include tree does NOT
    ship `bluevk/BlueVK.h`, although `VulkanPlatform.h`
    includes it. No `bluevk::` symbol is referenced by that
    header or any header it pulls in (verified by grep), so the
    3-line shim in `app/src/main/cpp/filament-shim/bluevk/BlueVK.h`
    (includes `<vulkan/vulkan.h>` only) is sufficient to compile
    a subclass; the real BlueVK function table lives inside
    `libbackend.a`. The shim is on the include path AFTER the
    Filament tree, so a later release that ships the real header
    wins and the shim can be deleted. Proven by an NDK smoke
    compile before the module was written.
  - The filament-android AAR ships NO C++ static libs (only
    `libfilament-jni.so` for the Java API) and no prefab — so
    the Gradle/CMake link cannot come from the AAR. The static
    libs come from the extracted
    `filament-v1.81.0-android-native.tgz` (already on the VM):
    CMakeLists.txt gates the real build on `FILAMENT_NATIVE_DIR`
    pointing at its root, and builds the honest stub otherwise
    (the app still builds; VR still runs on the copy path).
    That Gradle link is UNVERIFIED — Gradle never runs here.
  - Host-link fixes (landing run, Dec 4, 2026 — the real host
    test link failed three times before these; all three live
    in `hidden_files/verify.sh`):
    1. **ABI namespace:** the NDK sysroot's libc++ headers
       declare `std::` in `__ndk1`, but the NDK's own host
       `libc++.a`/`.so` AND Filament's Linux libs were both
       built against upstream libc++ (`__1`) — verified by
       `nm` (0 `__ndk1` symbols in either; e.g.
       `VulkanPlatform::createSync` is defined as
       `std::__1::shared_ptr<...>` in `libbackend.a`). TUs
       compiled against the NDK headers referenced `__ndk1`
       symbols nothing provides. Fix:
       `hidden_files/libcxx-shadow/__config_site` (a copy of
       the NDK's with `__ndk1` → `__1`) placed FIRST on the
       include path — `<__config>` does a plain
       `#include <__config_site>`, so it shadows the NDK's.
    2. **No RTTI in Filament's libs:** `libbackend.a` defines
       `VulkanPlatform`'s vtable but no typeinfo for it, so a
       TU compiled with RTTI dies on "undefined symbol:
       typeinfo for `filament::backend::VulkanPlatform`".
       Fix: `-fno-rtti` on the host test compile, and the
       same flag on `xr_filament.cpp` in CMakeLists.txt so
       the Gradle link does not hit it either (Gradle link
       itself UNVERIFIED).
    3. **Missing libs:** `libbackend.a`'s OpenGL driver
       objects need `-lbluegl` and `libfilament.a` needs
       `-lzstd` (both archives were already on the VM, just
       not on the link line); the NDK host lib dir joins the
       rpath, since something in the link DT_NEEEDS
       `libc++.so` at run time.
- Kotlin: `quest/xr/NativeXrFilamentPlatform.kt` (kinds, facts,
  bridge interface, loader-missing object, parsers,
  `NativeXrFilamentPlatform`) + `quest/xr/JniXrFilamentPlatformBridge.kt`
  (two JNI calls, `String[3]` wire: kind / reason / xrResult),
  following the swapchain bridge pattern exactly.
- Activity wiring (best-effort, not fatal): Enter VR creates
  the platform after the swapchains — a failure never aborts
  Enter VR, the copy path still renders — and the status line
  reports it (`platformLine()`: ready, or unavailable with the
  reason + "(copy path in use)"). Exit VR destroys the platform
  after the frame spaces and before the session ends (it borrows
  the session's handles), and a destroy failure is reported in
  the exit message like the other teardown steps.
- `CMakeLists.txt`: the new sources join `libquest_xr`; the
  Filament real build is gated on `FILAMENT_NATIVE_DIR` (see
  above); without it the stub builds and CMake says so.

## Contract

- The live render path is STILL the host-staging copy: the
  renderer owns its own Vulkan engine and the driver still
  acquires/releases through `SwapchainEyeImagesAdapter`. The
  platform's `acquire`/`present`/`getSwapChainBundle` success
  paths are compiled (NDK + host) and host-tested only on their
  failure paths — no Engine exists yet to call them. Part 2
  (next M2 step): `Engine::create` on this platform + the
  renderer rewire to render straight into the XR swapchain
  images + retirement of the copy path. Until then the platform
  is created best-effort and reported, never depended on.
- The platform never owns the Vulkan instance / device / queue
  or the `XrSwapchain`s — the session module owns the Vulkan
  lifetime, the swapchain module owns the swapchains.
- No terrain yet. No real grid login attempted yet; no circuit
  opened against a real simulator. Everything is
  UNVERIFIED-ON-DEVICE.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK":

- Harness **338 checks, 0 failures** (was 323; +15 platform
  checks: JNI wire parsing incl. malformed/unknown/garbage-code
  cases, call parsing, `NativeXrFilamentPlatform` flag
  discipline, loader-missing bridge).
- Android compile clean (activity + login + session sources
  against android.jar, incl. the activity's platform wiring).
- NDK compile clean (real + stub): the platform TU compiles
  against the 1.81.0 native headers with the BlueVK.h shim.
- Host filament test **6/6 stub + 10/10 real** (stock loader,
  no runtime: create is Absent with a non-empty reason and no
  invented code, re-create answers the same kind, destroy
  succeeds, created() stays false, the platform /
  shared-context accessors are null; the stub answers
  LoaderMissing with the exact seam reason). The real build
  links the Filament 1.81.0 Linux static libs — the subclass
  vtable resolves, which is the link proof the NDK `-c` check
  cannot give. **Correction (landing run):** the counts above
  are the real ones — the draft doc said 11/11 + 11/11, which
  was wrong on both (the test has 6 stub checks and 10 real
  ones). The same draft was written before the real host link
  had ever run: it FAILED until three fixes landed in
  `hidden_files/verify.sh` (see below) — the "link proof" line
  only became true with them.
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real.
- No SDK downloaded; disk 52 GB free (below the 55 GB floor)
  — source-only work. Gradle never invoked. Nothing has run
  on a Quest.

## Notes

- No execution-risk flag fired this run.
- **Landing correction:** this doc was drafted by the
  interrupted eighteenth run (which wrote the code + docs but
  never verified or landed them — the working tree it left
  behind was uncommitted, and its "LANDED on main" line and
  11/11 host counts were written before any verify ran). The
  landing run reviewed the tree file by file, ran the full
  verify (which failed on the real host link until the three
  fixes above), corrected the counts, and landed it.
- Next M2 step: zero-copy part 2 (Engine on the platform +
  renderer rewire + copy-path retirement), then VR panels for
  the login form. Then first run on a Quest.
- Open questions for Joe unchanged (batched, not pinged):
  eye-tracking toggle defaults, Quest Pro access for M3,
  mirror rotation vs own loop vs manual, distribution route.
- Context from outside this run (Dec 4, 2026): Meta VR CLI
  `metavr` v1.11.0.60.18 is installed and signed in as
  kalaeon@gmail.com, with 35 agent skills from
  meta-quest/agentic-tools at `~/.agents/skills/` — see the
  quest goal's `files/metavr-testing-review.md`. Every metavr
  call needs `--allow-tls-interception`. A possible route for
  the first-run-on-Quest verification (XR simulator /
  `hz-quest-verify-first`) — not used by this run.
