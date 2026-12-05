# M2 zero-copy part 2 — Engine on the platform + renderer rewire

**Status:** landed. **UNVERIFIED-ON-DEVICE:** the Engine-on-the-platform
path has never run on a Quest; every claim about a live session is
first-run-on-hardware. What IS verified: the Kotlin harness checks,
the NDK compile checks (real + stub), and the host C++ tests
(stub + real, no runtime on this VM). Counts are in `verify.sh`
output, not here.

Part 1 (landed earlier) put a Filament `VulkanPlatform` subclass on
the session's Vulkan device. This step finishes the zero-copy path:
a Filament `Engine` is created on that platform, one Filament
`SwapChain` is created per XR swapchain, and the renderer renders
straight into the XR images — no copy, no intermediate render
target. The copy path stays as the fallback.

## Why the Engine cannot come from anywhere else (the single-copy rule)

The Filament Engine MUST be created by the code in
`libfilament-jni.so`, never by a second statically-linked Filament
copy. The Java renderer and the world scene create entities through
the JNI copy's `utils::EntityManager` singleton; an Engine from
another copy would look those entities up in a different singleton
(unknown ids / collisions). The platform subclass still links
`libbackend.a` (its vtable is not exported from the JNI `.so`) —
safe because the platform is only ever touched through virtual
calls by the JNI-copy Engine, and its methods touch no Filament
singletons (only the swapchain module, the Vulkan API, and
header-only utils). The host test links static libs only (one copy
on host), same ABI.

Evidence (Filament 1.81.0, on-VM AAR, verified Dec 4, 2026):

- Java `Engine.Builder` has `backend()`, `sharedContext(Object)`,
  `config()`, `featureLevel()`, `paused()`, `feature()`,
  `colorGrading()` — **no `platform()` method**. `Platform` is
  package-private abstract; only the default `Platform.get()`. So
  **1.81.0's Java API offers no public custom-platform path**.
- `Engine(long nativeObject, Config config)` is a **private**
  constructor that only stores the pointer + config (no native
  call, no registration). `Engine.Config()` has a public no-arg
  constructor. `Engine.getNativeObject()` is public.
- `SwapChain.wrap(long)` is public static → `new SwapChain(ptr, null)`.
- `Engine.createSwapChainFromNativeSurface(NativeSurface, long)` /
  `NativeSurface(int, int)` do NOT carry a raw pointer — not usable.
- `libfilament-jni.so` exports `Engine::Builder::*` (backend,
  platform, sharedContext, config, build, ...) and **both**
  `Engine::destroy(Engine*)` and `Engine::destroy(Engine**)` (1913
  dynamic symbols total). It does **NOT** export the
  `VulkanPlatform` vtable/typeinfo or `utils::EntityManager::get`.

## The shape

```
native: xr_filament_engine_create()          -> Engine::create(VULKAN, platform, &g_shared_context)
        xr_filament_engine_destroy(ptr)      -> Engine::destroy(engine)
        xr_filament_engine_swapchain_create(engine, xrSwapchain)
                                             -> engine->createSwapChain((void*)xrSwapchain, 0)
        xr_filament_acquired_index(view)     -> platform's last_acquired_[view]
Kotlin: NativeXrFilamentEngine (bridge + parsers, same wire shape as
        the platform: kind / reason / xrResult / pointer-as-decimal)
        FilamentEngineFactory.wrapNativeEngine(ptr)
                                             -> reflection over the private
                                                Engine(long, Config) ctor
        FilamentStereoRenderer.ZeroCopySession (engine, left/right
        SwapChains, acquiredIndex lookup)
        StereoFrameDriver.renderFrameZeroCopy(frame, renderer, indices)
        FrameLoop zeroCopy branch (no acquire / release / copy)
```

- **Per-eye SwapChains:** native `engine->createSwapChain(
  (void*)xrSwapchainHandle, 0)` — the platform's `createSwapChain`
  maps the handle to its view. Kotlin wraps each pointer with
  `SwapChain.wrap(ptr)`.
- **Acquired indices:** the platform records the last acquired image
  index per view in `acquire()` (stays recorded across release);
  the frame loop reads it after the eye renders and hands it to
  `xrEndFrame`.
- **Link order in CMake:** `libfilament-jni.so` FIRST, then the
  static archives (archive members are pulled only for symbols
  still undefined when the archive is reached, so a later JNI `.so`
  would never be consulted for `Builder::build`).
- **Teardown order:** renderer (Engine) BEFORE platform — an Engine
  must never outlive its platform. Native platform destroy now
  refuses while an Engine exists. Once wrapped, the Java Engine
  object owns the native Engine lifetime (`engine.destroy()`); the
  native destroy entry point is only for the build-failure path
  (Engine created but never wrapped).

## Fallback discipline

The zero-copy build is best-effort. Any failure (no platform, no
Engine, a missing swapchain handle, a failed SwapChain) falls back
to the copy renderer and never aborts Enter VR. Partial builds are
torn down in the builder (unwrapped Engine destroyed natively;
wrapped Engine destroyed via the Java object). The activity's
`rendererLine()` reports "zero-copy" vs "copy path".

## What a Quest build needs (and what stays unverified)

- `app/build.gradle.kts` now passes `-DFILAMENT_NATIVE_DIR=` and
  `-DFILAMENT_JNI_DIR=` from gradle properties
  (`-PfilamentNativeDir=... -PfilamentJniDir=...`); unset means
  the stubs, so a plain build never fails on a missing dir.
- `FILAMENT_NATIVE_DIR`: the dir holding the Filament 1.81.0
  static libs for the Vulkan platform (`libbackend.a`,
  `libbluevk.a`, `libbluegl.a`, `libutils.a`, `libfilabridge.a`,
  `libfilaflat.a`, `libzstd.a` + headers).
- `FILAMENT_JNI_DIR`: the dir holding the AAR's extracted
  `jni/<abi>/libfilament-jni.so`.
- The `BlueVK.h` shim (`app/src/main/cpp/filament-shim/`) is still
  needed: Filament 1.81.0's released include tree does not ship it.
- **UNVERIFIED:** the Gradle build itself never runs on the dev VM
  (it was fixed there Dec 4, 2026 — a later run can verify this
  build for real), and nothing here has run on a Quest: the shared
  context from a live session, `createSwapChain` / `acquire` /
  `present` against a live runtime, the Engine-on-platform render,
  and the render-target layout the customization assumes are all
  first-run-on-hardware items.

## Open questions

- Is the reflection wrap of the private `Engine(long, Config)`
  constructor stable across the Filament versions we will pin?
  (It fails loudly — `IllegalStateException` — if Filament changes
  it, and the activity falls back to the copy path.)
- Does `Engine::create` on the platform want the shared context
  pointer as `void*` (current) or a `SharedContext` wrapper on
  newer Filament? 1.81.0's `Engine::create` takes `void*`.
- Should the Engine's `Config` stay default, or do we need to
  tune `stereoscopicType` / `commandBufferSize` for the Quest?
