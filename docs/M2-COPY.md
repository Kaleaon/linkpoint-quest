# M2 native copy — Filament read-back into the swapchain images (Dec 3, 2026)

Status: copy step landed. Filament's offscreen-target pixels now
reach the runtime-owned swapchain images through a native
host-staging copy. What has NOT landed: the frame loop that drives
this path — the headset still shows nothing until
`xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` / `xrEndFrame`
drives the renderer through the driver. Nothing has run on a
Quest. Everything is UNVERIFIED-ON-DEVICE until a real Quest runs
it.

## The path, and why it is host-staging

Filament 1.81.0 documents no Vulkan path for rendering into a
runtime-owned `VkImage` (`importTexture` is OpenGL/Metal only;
`setExternalImage` takes an `AHardwareBuffer`, not a `VkImage` —
see docs/M2-FILAMENT.md). The two Vulkan devices never share a
`VkImage` directly: Filament creates its own device, the OpenXR
session creates its own through the enable2 helpers. So this step
is a host-staging read-back:

1. Filament renders each eye into its own offscreen target.
2. After `render()`, inside the frame, the renderer issues a
   `readPixels` per eye into a direct `ByteBuffer` (colour
   texture usage is `COLOR_ATTACHMENT or BLIT_SRC` — `readPixels`
   needs the texture's `TextureUsage::BLIT_SRC`).
3. After `endFrame`, the renderer waits on a Filament `Fence`
   (FLUSH, bounded 100 ms) for both read-backs to complete.
4. The driver hands the finished pixels to the copy pipeline
   with the eye's swapchain view facts (index, extent, format).
5. Native code uploads the pixels into the acquired swapchain
   image on the XR session's Vulkan device (staging buffer +
   `vkCmdCopyBufferToImage`), with the layout transitions the
   spec requires, then the driver releases the image.

The zero-copy replacement — running Filament on the XR session's
Vulkan device so it renders straight into the swapchain images —
is the documented follow-up. It needs a Filament engine bound to
a foreign device, which this step deliberately does not attempt.

## Copy contract

- **Formats** (pinned from the NDK's `vulkan_core.h`):
  `VK_FORMAT_R8G8B8A8_SRGB` = 43 (direct memcpy — both sides
  sRGB-encoded, bytes transfer as-is) and
  `VK_FORMAT_B8G8R8A8_SRGB` = 50 (per-pixel R↔B swizzle in
  native code). No other format is a supported copy format; an
  unsupported format is rejected before any native call.
- **Layouts:** an acquired swapchain image starts UNDEFINED.
  The copy transitions UNDEFINED → TRANSFER_DST_OPTIMAL →
  copy → COLOR_ATTACHMENT_OPTIMAL. The OpenXR spec requires
  COLOR_ATTACHMENT_OPTIMAL at release (Khronos forum evidence:
  "According to the spec the layout is supposed to be
  VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL"; validation errors
  occur when the image is in another layout at release).
- **Validation:** the native copy validates the request before
  touching the device — pixel extent must equal the view's
  recommended size, the destination format must equal the view's
  format, and the format must be supported. A caller bug is
  rejected in Kotlin without a native call (the JNI bridge's
  guards), and in native code again before the copy.
- **Timing bounds:** read-back Fence wait 100 ms
  (`READBACK_WAIT_NS = 100_000_000L`); native copy fence wait
  1 s (same bound as the swapchain wait).
- **Frame discipline:** the driver's copy hook runs after BOTH
  eyes render and before either image releases — the read-back
  only completes once the frame ends, so a copy cannot run
  mid-frame. A copy failure for one eye never hides the other:
  both eyes are attempted, failures are collected, and the frame
  then throws. A frame with no read-back pixels is a SKIPPED
  copy, not a failure (the renderer may legitimately have no
  pixels when a read-back timed out).

## What landed

- Native: `app/src/main/cpp/xr_copy.h` / `xr_copy.cpp` /
  `xr_copy_jni.cpp` — `CopyKind` COPIED / ABSENT / LOADER_MISSING
  / ERROR; pure helpers `copy_format_supported`,
  `copy_needs_swizzle`, `swizzle_rgba_to_bgra`,
  `validate_copy_request`; the real copy with a cached command
  pool + staging buffer + fence (recreated on extent change) and
  `destroy_xr_copy()` for teardown. The session's `SessionState`
  gained a cached `VkQueue` (via `vkGetDeviceQueue` after device
  creation); `cleanup_state()` calls `destroy_xr_copy()` after
  `destroy_xr_swapchains()`, before `vkDestroyDevice`.
  `xr_session.h` gains `XrVulkanHandles` + the
  `xr_session_vulkan_handles()` accessor — and the
  `#include <vulkan/vulkan.h>` the header was missing (it was
  included before vulkan.h in every TU, which the NDK build
  caught: `VkInstance`/`VkPhysicalDevice`/`VkDevice`/`VkQueue`
  unknown at `xr_session.h:116-120`).
- Swapchain facts: `SwapchainViewFacts` + `xr_swapchain_view()`
  in `xr_swapchain.h/.cpp` (both builds) — the pipeline needs
  the view's extent and format, not just its index.
- Kotlin: `quest/xr/NativeXrCopy.kt` (`XrCopyFacts` /
  `XrCopyBridge`, `parseNativeCopy`, `NativeXrCopy`) +
  `quest/xr/JniXrCopyBridge.kt` (same library, same degrade;
  `String[3]` wire: kind / reason / vkResult) +
  `quest/render/EyeCopyPipeline.kt` (`EyeReadbackSource` fun
  interface, `EyeCopyPipeline` — copies both eyes, one failure
  never hides the other, missing pixels skip; counters
  `copiesSucceeded` / `copiesFailed` / `copiesSkipped` /
  `lastFailure`).
- Driver: `StereoFrameCopy` fun interface + `renderFrame` gains
  `copy: StereoFrameCopy? = null` (requires a swapchain when
  set); `renderFrameWithCopy` acquires LEFT → renders LEFT →
  acquires RIGHT → renders RIGHT → copies → releases RIGHT then
  LEFT (release order is right-then-left so the LEFT image is
  held the shortest — both releases happen even when the copy
  throws).
- Renderer: `FilamentStereoRenderer` gains a `readbackEnabled`
  constructor param (default false — the copy path is opt-in
  per construction); the colour texture usage gains BLIT_SRC;
  per-eye direct `ByteBuffer`s + pending flags; `issueReadback`
  after `render()` inside the frame; `waitForReadbacks()` on the
  Fence (FLUSH, 100 ms); `finishFrame()` implements
  `EyeReadbackSource`; `destroy()` drains pending read-backs
  first so no callback lands on a dead engine.
- Activity: Enter VR creates the renderer with
  `readbackEnabled = true` and wires an `EyeCopyPipeline`;
  Exit VR nulls the pipeline before destroying the renderer;
  the status line gains the copy counts.

## Filament 1.81.0 API facts (verified against the v1.81.0 sources)

- `readPixels(RenderTarget, x, y, w, h,
  PixelBufferDescriptor)` must be called within a frame (after
  `beginFrame`, before `endFrame`), typically after `render()`;
  its callback fires on the main thread, typically after
  multiple frames. "It is also possible to use a Fence to wait
  for the read-back" — this step uses the Fence, not the
  callback, so the pixels are in hand before the copy.
- "readPixels() is intended for debugging and testing. It will
  impact performance significantly." — this is an interim path
  (see below); the doc says so and the code does not hide it.
- The nested `Texture.PixelBufferDescriptor` class is
  `@Deprecated` in 1.81.0 ("Use
  `com.google.android.filament.PixelBufferDescriptor` instead")
  — this step uses the top-level class; its `(Buffer, Format,
  Type)` constructor is not deprecated. The NDK-free android
  compile caught the deprecation warning on the nested class
  first; fixed before landing.
- `Fence.Mode` FLUSH / DONT_FLUSH; `FenceStatus` ERROR /
  CONDITION_SATISFIED / TIMEOUT_EXPIRED;
  `Engine.createFence()` / `destroyFence()` / `flushAndWait()`.
- `Texture.Builder.usage(int)` is a bitmask — BLIT_SRC ORs in
  with COLOR_ATTACHMENT.

## Performance note (honest)

`readPixels` is Filament's debugging read-back: it stalls the
GPU pipeline and copies the full frame through host memory
every frame, on top of the staging upload. At the 72 Hz panel
budget (13,888,889 ns) this step is expected to cost frames —
the driver's dynamic render scale (1.0 → 0.75 → 0.5) is the
mitigation in the interim, not a fix. The follow-up is the
zero-copy path (Filament on the XR session's Vulkan device);
until then the headset will show the world, slowly, rather
than not at all.

## Verification

`hidden_files/verify.sh`: harness **175 checks, 0 failures**
(was 158; +17 copy checks: parse copied / absent-keeps-reason /
error-keeps-vk-code / malformed-degrades-loader-missing / unknown
kind / garbage vk code, loader-missing bridge, native guards
reject caller bugs, native copy success keeps facts + format,
driver copy hook order / both-released-on-throw / left-released
on right-acquire-failure / no-swapchain caller bug, pipeline
both eyes / other-eye-on-failure / skip-on-no-pixels /
missing-image-fails-one-eye) + android.jar compile clean
(no deprecation warning after the top-level
`PixelBufferDescriptor` switch) + NDK compile clean (real +
stub; the `xr_session.h` vulkan.h include fixed the 6-error
failure the first run caught) + host probe test 5/5 stub + 4/4
real + host session test 12/12 stub + 14/14 real + host
swapchain test 17/17 stub + 18/18 real + host copy test **22
checks stub + 23 real, 0 failures** (pure format / swizzle /
validation helpers in both builds; stub copy is LoaderMissing;
real copy without an attached session is Absent with a real
VkResult code). One label fix found by re-reading the host
test before landing: format 100 is `VK_FORMAT_R32_SFLOAT` —
a real VkFormat, just not a supported copy format — the check
label said otherwise; fixed and re-verified clean. No SDK
downloaded; disk stayed 53 GB (below the 55 GB floor) —
source-only work. Gradle never invoked. Nothing has run on a
Quest.

## Still M2 (next steps, in order)

1. Frame loop (`xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` /
   `xrEndFrame`) driving the renderer through the driver — the
   headset shows nothing until this lands.
2. World sync behind `FilamentWorldScene` (vendored trunk
   `WorldRenderer` sync: objects / terrain / environment).
3. Zero-copy path: Filament on the XR session's Vulkan device
   (replaces this host-staging copy; needs a Filament engine
   bound to a foreign device).
4. VR panels (quad layers) for the login form.
5. First run on a Quest.

## Open questions for Joe (unchanged, batched — not pinged)

Eye-tracking toggle default + split toggles; Quest Pro access for M3;
mirror rotation vs own loop vs manual; distribution route.
