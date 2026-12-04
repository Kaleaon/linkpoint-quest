# M2 Filament renderer — stereo render core (Dec 3, 2026)

Status: renderer core landed, and the native copy from the
offscreen targets into the swapchain images has since landed
too (docs/M2-COPY.md) — the renderer now issues per-eye
`readPixels` into direct `ByteBuffer`s when built with
`readbackEnabled = true` (colour texture usage
`COLOR_ATTACHMENT or BLIT_SRC`), and the driver copies those
pixels through `EyeCopyPipeline` after both eyes render. What
has NOT landed: pixels in the headset — the frame loop that
drives this path is the next M2 item, and nothing has run on a
Quest. Everything is UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## What landed

- `app/src/main/kotlin/app/linkpoint/quest/render/FilamentStereoRenderer.kt`
  — `FilamentStereoRenderer : StereoEyeRenderer`. Owns the
  `Engine` (`Backend.VULKAN` — the OpenXR session is Vulkan-bound,
  so the flat world's OpenGL engine is not reused), a headless
  `SwapChain` (the width/height `createSwapChain`, no window in
  VR), a `Renderer`, and one `Camera` + `View` per eye sharing the
  world scene. Each eye renders into its own Filament-owned
  offscreen target (sRGB 8-bit RGBA colour + DEPTH24 depth, at
  the swapchain size for the eye's region; the driver's scaled
  viewport clips inside it when the render scale drops).
  Post-processing is off, as in the flat world.
- `app/src/main/kotlin/app/linkpoint/quest/render/SkyboxWorldScene.kt`
  — the placeholder behind the `FilamentWorldScene` seam: the
  flat world's sky (the trunk `Lighting` default `(0.36, 0.56,
  0.86)`, not invented) and nothing else. The world sync (the
  trunk `WorldRenderer`'s object/terrain/environment sync) lands
  behind the same seam next; the renderer does not change.
  (Superseded Dec 4, 2026: the world sync landed as
  `SyncedWorldScene` — docs/M2-WORLD-SYNC.md — and this file
  was deleted; the seam gained the head position.)
- `app/src/main/kotlin/app/linkpoint/quest/xr/StereoFrustum.kt`
  — pure-Kotlin recovery of the asymmetric frustum planes behind
  the rig's projection matrix (exact inversion of the rig's own
  `frustum()` construction; harness-checked round-trip).
- Native image-handle plumbing: `xr_swapchain_image_handle(view,
  image)` in `app/src/main/cpp/xr_swapchain.h` / `.cpp` (the raw
  `VkImage` as a `uint64_t`, 0 when none — never owned by the
  caller), `nativeImageHandleRaw` in `xr_swapchain_jni.cpp`,
  `XrSwapchainBridge.imageHandle` /
  `NativeXrSwapchain.imageHandle` in
  `quest/xr/NativeXrSwapchain.kt` (0 when not created or out of
  range, never a native call for a negative index).
- Gradle: Filament **1.81.0** (`gradle/libs.versions.toml` +
  `app/build.gradle.kts`, `filament-android` only — no
  `filamat-android`: no runtime material compilation in this
  step). The pin is the trunk's current one, read off remote
  main this run; the local android-seed still says 1.53.4 and is
  stale.
- Activity: Enter VR now does attach → create swapchains →
  create renderer → begin; a failed renderer create destroys the
  swapchains and detaches, so Enter VR retries cleanly (same rule
  as a failed swapchain create). Exit VR ends the session, then
  destroys the renderer. The status line reports the renderer
  (Filament 1.81.0, Vulkan, sky scene, eyes rendered).

## Per-eye camera setup

`setupCamera` takes the driver's `StereoEyeFrame` and nothing
else:

- `lookAt` is the `EyeView` triple verbatim (the rig's
  convention — eye, target, up — is exactly what Filament's
  `lookAt(eye, target, up)` takes).
- The projection is the driver's matrix recovered through
  `StereoFrustum.fromProjection` into Filament's asymmetric
  `setProjection(PERSPECTIVE, left, right, bottom, top, near,
  far)` — the Java overload's plane order, verified against
  Filament 1.81.0's `Camera.java` (v1.81.0 tag, raw GitHub).
  `near` / `far` are the driver's own planes (0.05 m / 512 m).

## Frame discipline

The driver renders LEFT then RIGHT, every frame. The LEFT eye
opens the Filament frame (`beginFrame` on the headless
swapchain); the RIGHT eye renders, then closes it (`endFrame`).
A `beginFrame` that returns false skips the eye and counts it
— never rendered into a frame that never began. A render throw
closes the open Filament frame before propagating, so the next
frame starts clean; a LEFT throw after opening the frame is
closed by the next LEFT eye before it opens a new one. The
world sync runs once per frame (on the LEFT eye), not once per
eye. Counters: `eyesRendered` / `eyesSkipped` / `eyesFailed`.

## Finding: no documented Vulkan import for the runtime's images

The swapchain step's SCOPE line said the renderer would
"import" the swapchain images. That path does not exist in
Filament 1.81.0 for Vulkan, checked this run against the
v1.81.0 sources (raw GitHub, tag v1.81.0):

- `Texture.Builder.importTexture(long)` documents OpenGL
  (`GLuint`) and Metal (`id<MTLTexture>`) only — no Vulkan
  entry, in the Java `Texture.java` and the C++ `Texture.h`
  alike.
- `Texture.setExternalImage(Engine, long)` takes a platform
  external image (`AHardwareBuffer` on Android/Vulkan), not a
  raw `VkImage`.
- The `Camera` doc's stereoscopic section (head space +
  `setEyeModelMatrix` / `setCustomEyeProjection`, multiview
  `RenderTarget`) is Filament's stereo API, but it still needs a
  Filament texture as the target — it does not wrap a
  runtime-owned `VkImage` either.

So the renderer draws into its own offscreen targets and the
pixels reach the headset through a native copy, not an import.
The copy step needs, per acquired image: the Filament-owned
target's `VkImage` (C++ backend API — the Java API exposes the
Filament `Texture` object, not its `VkImage`), the runtime
image's `VkImage` (now plumbed: `xr_swapchain_image_handle`),
and a layout transition + `vkCmdCopyImage`/`vkCmdBlitImage` on a
queue the Filament engine and the XR session share — which
raises the device-sharing question (the XR session creates its
own Vulkan device via the enable2 helpers; Filament creates its
own). That step is the next M2 item; it is not faked here. The
runtime's two candidate formats are pinned from the NDK's
`vulkan_core.h`: `VK_FORMAT_R8G8B8A8_SRGB` = 43 (the offscreen
target's format, `SRGB8_A8`) and `VK_FORMAT_B8G8R8A8_SRGB` = 50
(no Filament `InternalFormat` — the copy converts).

## The flat-world hook, honestly

`FilamentWorldScene` is the hook: the renderer owns the engine,
cameras, views, and targets; the scene implementation owns the
`Scene` and its per-frame update. The trunk `WorldRenderer`
cannot be vendored in one step — it pulls the whole world
pipeline (`ViewerSession`, scene store, `Materials`,
`GpuTextures`, `TerrainRenderer`, `EnvironmentRenderer`,
particles) — so this step lands the seam + the sky-only scene
and the world sync is the following item. What the headset
would show at this step is the world's sky, not a world; the
doc and the activity say so.

## Verification

`hidden_files/verify.sh`: harness **158 checks, 0 failures**
(was 147; +11: frustum symmetric / asymmetric / round-trip /
wrong-size / non-finite / non-positive-scale / bad near-far,
image handle created / not-created / out-of-range /
loader-missing) + android.jar compile clean against the
Filament 1.81.0 classes.jar (renderer + sky scene + activity)
+ NDK compile clean (real + stub, probe + session + swapchain
with the new handle accessor) + host probe test 5/5 stub + 4/4
real + host session test 12/12 stub + 14/14 real + host
swapchain test 17/17 stub + 18/18 real (was 15/15 + 16/16; +2
image-handle checks each: no-swapchains and out-of-range view
are !ok, zero, with a reason). Real create on this no-runtime
VM answers Error as before. No SDK downloaded; disk stayed
53 GB (below the 55 GB floor) — source-only work. Gradle never
invoked. Nothing has run on a Quest.

One fix found by verification: `VkImage` is a dispatchable
handle (a pointer type), so the C++ cast to `uint64_t` must be
`reinterpret_cast`, not `static_cast` — the NDK build caught
it, fixed, re-verified clean.

## Still M2 (next steps, in order)

1. Frame loop (`xrWaitFrame` / `xrBeginFrame` / `xrLocateViews`
   / `xrEndFrame`) driving the renderer through the driver —
   the headset shows nothing until this lands.
2. World sync behind `FilamentWorldScene` (vendored trunk
   `WorldRenderer` sync: objects / terrain / environment).
3. Zero-copy path: Filament on the XR session's Vulkan device
   (replaces the host-staging copy; see docs/M2-COPY.md).
4. VR panels (quad layers) for the login form.
5. First run on a Quest.

## Open questions for Joe (unchanged, batched — not pinged)

Eye-tracking toggle default + split toggles; Quest Pro access for M3;
mirror rotation vs own loop vs manual; distribution route.
