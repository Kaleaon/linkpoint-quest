# M2 frame loop — `xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` / `xrEndFrame` (Dec 3, 2026)

Status: frame loop landed. The renderer now runs once per frame
on its own thread, driven by the runtime's frame pacing, and the
headset should show the sky scene (first run on a Quest still
unverified — everything is UNVERIFIED-ON-DEVICE until a real
Quest runs it).

## The loop, in order

One iteration of `FrameLoop.runOnce()` (`app/linkpoint/quest/xr/FrameLoop.kt`):

1. **Poll events** — `xrPollEvent` drain (bounded, 32 per call),
   latest session state only. STOPPING / EXITING / LOSS_PENDING
   stops the loop before it waits for a frame that will not come.
   Instance-loss-pending maps to LOSS_PENDING the same way.
2. **Wait** — `xrWaitFrame`: predicted display time + period,
   `shouldRender`. A failed wait stops the loop (the session is
   gone); the loop never spins on a dead session.
3. **Begin** — `xrBeginFrame`. Every waited frame is begun and
   ended, rendered or not, so the runtime keeps its pacing.
4. **No render this tick** (`shouldRender` false) — `xrEndFrame`
   with no layers (an empty frame), counted, loop continues.
5. **Locate** — `xrLocateViews` for the waited display time, plus
   `xrLocateSpace` on the VIEW space for the head pose, both in
   the LOCAL reference space. A failed locate ends the frame empty
   and the loop continues; a pose whose position or orientation
   is not valid skips the frame (empty frame, counted), never
   renders from a pose the runtime did not stand behind.
6. **Render** — the located poses become the driver's
   `StereoHeadPose` (head pose + per-eye poses + FOVs + predicted
   display time) and the driver renders LEFT then RIGHT through
   the swapchain images, then the copy lands both eyes' pixels.
   A renderer or copy throw ends the frame empty (the driver has
   already released the images in its `finally`) and the loop
   continues — one bad frame never kills VR.
7. **End** — `xrEndFrame` with the projection layer: the two
   located views' poses + FOVs, the swapchain handles, full-image
   rects, and the image indices the driver acquired (recorded by
   a recording adapter around the swapchain hook — the loop never
   asks the driver for them). The images are released by the
   driver before the end, as the spec requires. A failed end
   stops the loop.

## Loop contract

- **Spaces:** LOCAL + VIEW reference spaces, created once per VR
  session (`createFrameSpaces`, after the begin) and destroyed
  before the end (`destroyFrameSpaces`). The session cleanup
  destroys them first if they are still standing, so a live space
  never outlives its session. Identity pose for both spaces.
- **Views:** exactly 2 (PRIMARY_STEREO, view 0 LEFT, view 1
  RIGHT) — a runtime that reports any other count is an error,
  never a half-built frame. The whole shell (swapchains, driver,
  renderer) is built on stereo being two views.
- **Locate time:** the locate must use the waited frame's
  predicted display time; a different time is a caller error.
  The end submits the same display time.
- **Empty frames:** `shouldRender == false`, a skipped frame, or
  a failed frame all end with no layers. The runtime still gets
  its begin/end pair every tick.
- **Thread:** the loop runs on its own daemon thread
  (`frameLoopThread` in the activity), started after the frame
  spaces are created, stopped on Exit VR with a bounded 5 s join
  — a thread stuck in `xrWaitFrame` is reported, never blocks the
  exit. `requestStop()` is the only cross-thread signal
  (`@Volatile`); counters are written by the loop thread only.
- **Environment blend mode:** OPAQUE. Passthrough is not wired
  (a later step, if Joe wants it).

## The native side

`xr_frame.h/.cpp` + `xr_frame_jni.cpp` follow the module pattern
(probe / session / swapchain / copy): single static state, kinded
results, real codes only, honest stub without the SDK. The frame
module borrows the session (`xr_session_handles()`) and the
swapchain handles (`xr_swapchain_handle()` — new accessor on the
swapchain module, for the endFrame layer; the copy step uses the
image handle instead). The JNI wire is `String[]` per call: wait
is 6 fields, locate is `12 + 12 * viewCount` (36 on success, 4
on failure), calls and events are 3 / 4 fields; head and view
validity ride as flag bits (bit0 position valid, bit1
orientation valid). Kotlin-side caller-bug guards (no spaces,
no begun frame, second create) reject without a native call,
like the copy step's guards.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK":

- Harness **208 checks, 0 failures** (was 175; +33 frame checks):
  wire-format parses (wait / views / call / events, ok + error
  + malformed + unknown kind/state), loader-missing bridge,
  native flags + caller-bug guards (zero native calls on a
  guard), session frame-spaces-require-running, and the loop
  driver itself: one frame in exact order
  (poll → wait → begin → locate → acquire-LEFT → render-LEFT →
  acquire-RIGHT → render-RIGHT → copy → release-RIGHT →
  release-LEFT → end with layers 7/9), empty frame on
  `shouldRender == false`, locate failure ending empty and the
  loop continuing, invalid pose skipping, renderer throw ending
  empty and the loop continuing, stopping event / wait failure /
  end failure stopping the loop, `run(3)` rendering three
  frames, `requestStop` stopping the run.
- Android compile clean (activity + session + loop + bridges).
- NDK compile clean (real + stub, incl. the new `xr_frame`
  module and the `xr_swapchain_handle` accessor).
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host copy
  22 stub + 23 real; host frame **19 stub + 20 real, 0
  failures**.
- No SDK downloaded; disk stayed 53 GB (below the 55 GB floor)
  — source-only work. Gradle never invoked. Nothing has run on
  a Quest.

## What is next

- World sync behind `FilamentWorldScene` (vendored trunk
  `WorldRenderer` sync: objects / terrain / environment) — the
  sky scene is all the headset shows until then.
- Zero-copy path: Filament on the XR session's Vulkan device
  (replaces the host-staging copy; the loop's copy hook stays).
- VR panels (quad layers) for the login form.
- First run on a Quest.
