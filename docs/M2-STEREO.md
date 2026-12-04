# M2 stereo in-world — the frame driver (Dec 3, 2026)

Status: first M2 step landed. The stereo frame driver is in place
and verified; the session attach, swapchain, and Filament renderer
are the next M2 steps. Everything is UNVERIFIED-ON-DEVICE until a
real Quest runs it.

## What landed

`app/src/main/kotlin/app/linkpoint/quest/xr/StereoFrame.kt` — pure
Kotlin, no Android imports, no native code, no Filament imports:

- `StereoHeadPose` — the head pose for one frame as the runtime
  reports it: position + orientation quaternion, per-eye FOVs from
  `xrLocateViews`, optional per-eye poses from `xrLocateViews`,
  predicted display time (carried through, never computed here).
- `StereoFrame` / `StereoEyeFrame` — both eyes of one frame: a
  `lookAt` triple + asymmetric projection + viewport per eye.
- `StereoEyeRenderer` — the Filament plug point: one call per eye
  (`renderEye(frame, eyeFrame)`), LEFT then RIGHT, every frame.
- `StereoFrameDriver` — the frame discipline: `beginFrame(pose)` ->
  `renderFrame(frame, renderer)`. `renderFrame` renders both eyes
  and ends the frame; there is no separate `endFrame` to forget.

## Rules the driver pins

1. **Every view/projection number comes from the vendored
   `XrCameraRig`.** No constants re-derived here. The live path
   uses the runtime's per-eye poses VERBATIM (the runtime already
   applies the wearer's IPD); the rig's IPD split (0.064 m) is the
   fallback only, when the runtime supplies no per-eye poses. A
   pose with only one eye's runtime pose is malformed — the frame
   is skipped, never half-built.
2. **Frames render only while the session is SESSION_RUNNING**
   (the trunk state machine). A frame that cannot be built (not
   running, non-finite pose, bad FOV, negative display time) is
   SKIPPED and counted — never thrown, never faked with an
   invented pose.
3. **Eyes render LEFT then RIGHT**, every frame, in that order
   (harness-checked).
4. **Dynamic render scale protects the frame rate** (ARCHITECTURE.md):
   budget 1/72 s (13,888,889 ns — 72 Hz is the slowest common Quest
   panel mode). A frame over budget steps the scale down one notch
   (1.0 -> 0.75 -> 0.5); 30 consecutive frames under 75% of budget
   step it back up. Scale never exceeds 1.0, never drops below 0.5.
5. **Frame discipline is enforced, not documented:** a second
   `beginFrame` while a frame is in flight throws; `renderFrame`
   on a frame that is not in flight throws; a renderer throw is
   counted (`framesFailed`) and the frame still ends (scale updated).
6. **Viewports:** `SIDE_BY_SIDE` (one double-wide image, left eye
   takes the left half) or `PER_EYE` (one image per eye, full
   image each). Render scale applies to the eye's pixel size;
   viewports are never below 1x1.
7. **Planes:** near 0.05 m (hands/controllers don't clip), far
   512 m (the flat world's draw distance).

## What the trunk does NOT provide

Checked Dec 3, 2026 at trunk main head `e5839404`: the trunk's
`core/xr` still contains only `XrCameraRig.kt` + `XrSession.kt`
(both blob SHAs unchanged from the M1 pins — no re-vendoring
needed). There is NO Filament XR frame contract file in the trunk
to consume. The trunk's stereo work so far is the flat world's
stereoscopic preview (per-eye refraction pass, same head). So the
frame driver is shell-owned code built on the two vendored seam
files — see `docs/SEAM.md` rule 2, corrected this run.

## Verification

`hidden_files/verify.sh`: harness **102 checks, 0 failures**
(was 81; +21 stereo checks: constants, IPD-split vs verbatim
runtime poses, pose-orientation rotation, mixed-pose skip,
session gate + LEFT/RIGHT order, invalid pose/FOV/display-time
skips, double-begin + foreign-frame throws, renderer-throw
accounting, scale down / floor / step-up / hold, side-by-side +
per-eye viewports, 1px floor, width validation) + android.jar
compile clean + NDK compile + host probe tests unchanged.

**Update (Dec 3, 2026):** the native session attach, the swapchain,
the Filament renderer, and the native copy have since landed in
that order — see `docs/M2-FILAMENT.md` for the renderer's contract
and `docs/M2-COPY.md` for the copy contract (host-staging
read-back via `readPixels` + Fence, native upload on the XR
session's Vulkan device; the driver's `renderFrameWithCopy`
acquires LEFT → renders LEFT → acquires RIGHT → renders RIGHT →
copies → releases RIGHT then LEFT). The driver still has no frame
loop to drive it (next M2 item).

## Still M2 (next steps, in order)

1. Frame loop (`xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` /
   `xrEndFrame`) driving the renderer through the driver — the
   headset shows nothing until this lands.
2. World sync behind `FilamentWorldScene` (vendored trunk
   `WorldRenderer` sync: objects / terrain / environment).
3. Zero-copy path: Filament on the XR session's Vulkan device
   (replaces the host-staging copy; see docs/M2-COPY.md).
4. VR panels (quad layers) for the login form — the flat form
   stays usable until then.
5. First run on a Quest.
