# M5 face-tracking evaluation, part 2 — per-frame face sampling (landed Dec 5, 2026)

The second M5 chunk: the shell now actually *reads* the face
every frame — one visual-only `XR_FB_face_tracker2FB`, sampled
once per frame at the frame loop's predicted display time, its 70
weights smoothed into one `FaceFrame` the avatar drive will
consume. Nothing moves yet: no Bento facial bone or blendshape
is driven from the weights (that is step 3). Everything remains
UNVERIFIED-ON-DEVICE until a real Quest Pro runs it.

## What it does per frame, in order

1. The frame loop locates the head pose (M2 frame loop, unchanged).
2. The capture sampler solves the body pose (M3 sampling, unchanged).
3. The face sampler reads the face tracker at the same predicted
   display time and smooths one face frame from the weights.
4. The loop keeps rendering from the previous face when a sample
   fails — a failed face sample never fails the frame.

## Native tracker — `app/src/main/cpp/xr_face.{h,cpp}` + `xr_face_jni.cpp`

One tracker per session, owned by its own static `FaceState`
(the session's cleanup destroys it first, before the capture —
`xr_session.cpp` `cleanup_state()` — so no tracker can outlive
its session).

**Create (`create_xr_face_tracker`)** — best-effort, never
all-or-nothing: a tracker the attach did not enable is never
attempted; a missing entry point or a runtime that refuses the
tracker is recorded in the create facts and sampled invalid, it
never fails the create or a frame.

- Only when the attach enabled `XR_FB_face_tracking2`
  (`xr_session_capture_facts()`); otherwise the create answers
  OK with `face_created` false — the module exists, the tracker
  does not — and the activity builds no face sampler.
- The v2 entry points (`xrCreateFaceTracker2FB` /
  `xrDestroyFaceTracker2FB` / `xrGetFaceExpressionWeights2FB`)
  are resolved through `xrGetInstanceProcAddr`, not loader
  exports, like the hand / body trackers in the sampler.
- The tracker is created **visual-only**: the create info asks
  for `XR_FACE_TRACKING_DATA_SOURCE2_VISUAL_FB` and nothing else.
  Audio face tracking (microphone-inferred motion) is never
  requested — the feed refuses audio data if a runtime answers
  with it anyway.

**Sample (`sample_xr_face(display_time_ns)`)** — one
`xrGetFaceExpressionWeights2FB` with `XrFaceExpressionInfo2FB`
at the display time, into a 70-weight + 2-confidence array.
The weights are copied position-for-position from the runtime's
array, in `XrFaceExpression2FB` order (the same order as the
Kotlin `FaceExpression` enum) — never reordered, never
interpreted, never logged. The result carries the runtime's
`isValid` and the data source the runtime answered with, so the
feed can drop an invalid frame and refuse audio.

**Destroy (`destroy_xr_face_tracker`)** — destroys the tracker,
guarded per handle and per entry point; safe to call when
nothing was created.

**JNI wire** (`JniXrFaceBridge`, `NativeXrFace`) —
`String[]` over the JNI, parsed in Kotlin
(`parseNativeFaceCreate` / `parseNativeFaceSample`, garbage
numbers malform the whole sample — a bad field is never
silently treated as a valid face):

- Create → `String[5]`: `[kind, reason, xrResult,
  faceEnabled, faceCreated]`; enabled / created flags are `"1"`
  / `"0"` / `""` (`""` = not attempted).
- Destroy → `String[3]`.
- Sample → `String[78]` on success (`FACE_WIRE_FIELD_COUNT`
  = 4 + valid + data source + 70 weights + 2 confidences),
  `String[4]` `[kind, reason, xrResult, "0"]` on failure.
  Field layout: `[0]` kind, `[1]` reason, `[2]` xrResult,
  `[3]` timestampNs, `[4]` valid, `[5]` data source
  (`"VISUAL"` / `"AUDIO"`), `[6..75]` weights
  (`XrFaceExpression2FB` order), `[76..77]` confidences
  (lower face, upper face).

## Kotlin feed — `FaceSampler` + `NativeXrFace`

`FaceSampler(nativeFace, smoothingAlpha = 0.5)` owns the
previous frame's `FaceWeights` and hands one `FaceFrame` to
the frame loop per good sample. It **never throws** — a failed
sample, an invalid frame, or audio data is counted
(`samplesFailed`) and returns null; the frame loop renders on
from `lastFace`.

**Feed rules** (per sampled frame):

- **Invalid frame:** the runtime's `isValid` is false — the face
  cameras lost the face this frame. The sample is dropped and
  the previous face stands; the smoother is NOT reset, so the
  next valid frame blends from the last good face instead of
  jumping from neutral.
- **Audio data:** refused, counted as failed, never blended —
  microphone-inferred motion never leaks into a camera face
  (docs/M5-FACE-TRACKING.md rule 2). The tracker never requests
  it, so a refusal means a runtime answered with something it
  was not asked for.
- **Smoothing:** `FaceWeights.smoothedFrom` blends the previous
  frame toward the new one by the alpha (0 = hold, 1 = take the
  new frame unsmoothed). Provenance is capped by the weaker of
  the two, and a source change does not blend at all. The
  default alpha (0.5) is a starting value to tune on-device:
  a live face shows whether it lags or jitters.
- **Confidences:** the runtime's two region confidences ride
  the frame untouched — the avatar drive (step 3) decides what
  a low-confidence region means; this feed never thresholds
  them away.
- **Weights are consumed immediately and never stored beyond
  the frame that smooths them; they are never logged or
  reported** — the same redaction rule as gaze
  (EYE-TRACKING.md rule 5, extended here by design).

**Wiring** — `QuestVrSession.createFaceTracker()` (requires
`SESSION_RUNNING`; settles nothing — the face capability was
already resolved at attach) and `destroyFaceTracker()` (called
from `endSession()` before the native end, after the capture
destroy; `reset()` clears the face fields). `QuestVrActivity`
creates the tracker best-effort after the capture, builds the
`FaceSampler` only when the tracker actually exists (a headset
without face cameras is not a failure — no sampler, no
per-frame errors), passes it to the `FrameLoop` (optional
`face` param; sampling runs after the capture sample and before
`beginFrame`, so the face follows the head across skipped
frames), and the status line appends `"Face live."` or
`"Face unavailable: <reason>"`. A failed face sample never
fails the frame (`framesFaceSampled` / `framesFaceSampleFailed`
counters on the loop).

## Verification (host — no runtime, no headset)

- ProbeHarness section 41 (22 checks): wire count 78 +
  good-wire round-trip / failure array / short array / garbage
  weight / unknown data source / unknown kind; create-wire
  round-trip / not-enabled degrade / wrong length; sampler
  first-frame / smoothing blend / invalid-frame drop + previous
  stands / audio refusal + previous stands / sample-before-create
  guard (zero native calls) / second-create guard (one native
  call) / reset clears; session createFaceTracker requires
  SESSION_RUNNING + creates + endSession destroys + no-native
  loader-missing + reset clears; frame loop with face sampler
  (RENDERED, framesFaceSampled 1) and with a failing sampler
  (RENDERED, framesFaceSampleFailed 1).
- Host face test (`tools/xr_face_host_test.cpp`, stub + real,
  stock loader): pure facts (70 / 2 / wire 78), attach fails on
  this VM, create without a session is Error (real) /
  LoaderMissing (stub), sample without a created tracker is
  Error / LoaderMissing, destroy succeeds, re-create answers the
  same kind, capture facts unknown without attach. The session /
  swapchain / copy / frame / sample / filament / quad host tests
  now also link `xr_face.cpp` — the session cleanup destroys the
  tracker first.
- Android compile clean + NDK compile clean (real + stub).

## Honest gaps (owed, not hidden)

- **The avatar drive is HERE (step 3, landed Dec 5, 2026 —
  docs/M5-FACE-DRIVE.md).** Bento facial bones from the weights,
  blink joining the eye-bone drive, confidence-gated per region,
  driven the same frame the face was sampled, and the skinned
  system body wears the face through the bridge. The confidences
  ride the frame for the drive to use — and the drive uses them.
- **No in-viewer toggle yet.** The OS permission is read; the
  in-viewer face-tracking toggle (default off, proposed — Joe to
  confirm, same open question as eye tracking) is still owed;
  the live indicator is the status line's existing "Face live."
  + the driven bone count, which now includes the facial bones.
  The privacy re-check before any distribution is still owed.
- **Social (the other half of M5) is not started.** Presence,
  nameplates and the face-driven social cues in-world are
  separate chunks after the face pipeline proves out.
- **Smoothing alpha is a starting value** (0.5); a live face
  shows whether it lags or jitters.
- **Nothing here has seen a live signal.** All of the above is
  host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest Pro runs it.
