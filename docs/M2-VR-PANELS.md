# M2 VR panels (quad layers) for the login form (landed Dec 4, 2026)

The login form is a flat Android View in the activity, and a
headset wearer cannot see the flat activity — so the form's VR
presence is an OpenXR quad layer (`XrCompositionLayerQuad`)
submitted with the projection layer on rendered frames. This step
is the plumbing + a placeholder: the panel shows, the layer
submits, the state machine works. The live login form's pixels
(View → texture) are the follow-up; the placeholder must never be
mistaken for the form.

## What landed

- **Panel model — `VrPanel.kt` (pure Kotlin).** `VrPanelGeometry`
  (default 1024×512 px, 0.9 m × 0.45 m, 1.2 m in front of the
  head — about 41° across at the eye), `placePanelInFrontOfHead`
  (centre = head + head-forward × distance, orientation = head
  orientation), and `VrPanelController` (show / hide, per-frame
  `layerForFrame`). The orientation reads backwards until you
  remember the quad's front face is its +Z: the head looks along
  -Z, so a panel oriented like the head has its +Z pointing back
  at the wearer, its +X to the wearer's right and its +Y up, and
  the texture reads unmirrored. The panel follows the head every
  frame; it is not world-locked (a world-locked panel is a
  follow-up, not this step). The controller is thread-safe for
  its one cross-thread use: `visible` is volatile (set from the
  UI thread, read by the loop thread); the counters are written
  by the loop thread only, like `FrameLoop`'s.
- **Native quad swapchain — `xr_quad.h` / `xr_quad.cpp` /
  `xr_quad_jni.cpp`.** One swapchain for the panel, format picked
  from the runtime's enumerated list with the same preference
  order as the projection swapchains (R8G8B8A8_SRGB, then
  B8G8R8A8_SRGB, then the runtime's first offer — a first offer
  outside the two sRGB formats is a create-time error, because
  the fill only knows those two), usage COLOR_ATTACHMENT +
  TRANSFER_DST (the projection swapchains are colour attachment
  only — the fill uploads into the quad image). One call does
  acquire + wait (bounded 1 s) + fill + release, so the image
  the frame loop's layer references is already released before
  `xrEndFrame` — the same release-before-end discipline as the
  projection layers. A failed wait or fill still releases the
  image, so a failed frame can never wedge the next acquire.
  The fill is the copy step's staging pattern (command pool +
  staging buffer + fence, recreated on extent change; barriers
  UNDEFINED → TRANSFER_DST_OPTIMAL → copy → COLOR_ATTACHMENT_OPTIMAL;
  fence-wait bounded 1 s), with the pixels generated in software.
- **Placeholder pixels — `quad_panel_pixels` (pure C++).** A
  vertical dark-slate gradient, a 4 px teal accent border, and
  "LINKPOINT" over "LOGIN" in a 5×7 bitmap font (A–Z, 0–9,
  space; anything else renders as a space). RGBA8, top row
  first — the same convention as the copy step's pixels, so the
  upload swizzles R↔B for a BGRA runtime exactly like the copy
  does. The text is drawn only when the panel is big enough to
  hold it (≥ 340×300 — the default 1024×512 is); a smaller
  panel still gets the gradient + border.
- **Quad layer in `endFrame` — `xr_frame.h` / `xr_frame.cpp` /
  `xr_frame_jni.cpp`.** `end_xr_frame` takes an optional
  `XrQuadLayer` (image index + LOCAL-space pose + physical size).
  With a quad, the end submits two layers — projection first,
  quad second (the layers composite back-to-front in array order,
  so the panel sits in front of the world) — validated against
  the quad swapchain's facts (image index range, swapchain
  handle) and the layer's own checks (positive size, an image
  index). Without a quad, or on an empty frame, the end is
  exactly as before. The JNI takes the quad as an image index +
  a 7-double pose array + two sizes (-1 / null / 0 when there is
  no panel); a malformed pose array degrades to no quad layer,
  never a crash and never an invented pose.
- **Kotlin bridge — `NativeXrQuad.kt` / `JniXrQuadBridge.kt`.**
  `XrQuadFacts` / `XrQuadCallFacts` + `parseNativeQuad` /
  `parseNativeQuadCall` (the create wire is String[7], the call
  wire String[5] with a `VkResult` field) + the wrapper with the
  usual caller-bug guards (double create / acquire-before-create
  rejected in Kotlin without a native call) + the
  loader-missing bridge. `QuadImageSourceAdapter` adapts it to
  the controller's image source.
- **Frame loop — `FrameLoop.kt`.** Optional `panel` parameter
  (null when unwired — the loop renders exactly as before). On a
  rendered frame in either path (zero-copy or copy) the loop
  asks the panel for its layer from the frame's head pose and
  hands it to `endFrame` with the projection layer. A hidden
  panel or a failed panel acquire submits no quad layer, and the
  frame still renders — a panel failure never fails the frame.
- **Session + activity wiring.** `QuestVrSession` gains
  `createQuadSwapchain()` / `destroyQuadSwapchain()` (create
  requires READY; a failed create does NOT detach — the panel is
  best-effort, the flat form is still there — unlike a failed
  projection swapchain create). `endSession()` destroys the quad
  swapchain with the projection swapchains, and the session
  cleanup destroys it first if it is still standing. The
  activity creates the quad swapchain best-effort on Enter VR
  after the projection swapchains, shows the panel while the
  login form is up (before login), hides it on login success,
  never shows it when entering VR after login, and drops the
  controller on every Enter VR failure path and on Exit VR. The
  status line reports "Panel live." / "Panel unavailable:
  <reason>". CMakeLists.txt gains the two quad sources.

## Verification (host — no runtime, no headset)

- Full `verify.sh` exit 0 ("M2 verify OK"). Harness counts,
  android compile, NDK compile (real + stub, quad sources
  included), and all host tests (probe, session, swapchain,
  copy, frame, sample, filament, quad — stub + real) are
  recorded in the session note after the run; the doc's numbers
  below are filled from that run, never claimed before it.
- The Vulkan fill path and the quad layer in a live `xrEndFrame`
  need a session + quad swapchain, so they are
  first-run-on-hardware items — nothing here has run on a Quest.

## What is NOT in this step

- The live login form's pixels (View → texture): the panel
  shows the placeholder until that lands. The placeholder says
  LINKPOINT / LOGIN and must not be read as the form — it has no
  fields, no input, and no login action.
- Panel interaction (laser pointer / Touch to type or tap): the
  panel is display-only. Input is M4's Touch work.
- A world-locked panel: the panel follows the head every frame.
  It never blocks the world (it hides on login).
- Gaze / pose data in the panel: none — the panel shows static
  pixels, no capture is involved.

## Next M2 step

First run on a Quest (the whole M2 chain is host-verified only),
then the View → texture content for this panel. M3 next: local
avatar drive, then Layer 2.

UNVERIFIED-ON-DEVICE: nothing in this step has run on a Quest.
