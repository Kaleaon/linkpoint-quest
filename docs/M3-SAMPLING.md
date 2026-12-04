# M3 — Per-frame capture sampling

Landed Dec 4, 2026 (UNVERIFIED-ON-DEVICE). This is the chunk that
actually *reads* the capture sources every frame and solves one
pose from them. It sits on the attach seams from docs/M3-CAPTURE.md
(extensions enabled + support flags read + three-state
capabilities resolved) and feeds the core pose package from
docs/TRACKING.md (`TrackingTypes`, `TrackingMath`, `TwoBoneIk`,
`TorsoEstimator`, `HandMapper`).

What it does per frame, in order:

1. The frame loop locates the head pose (M2 frame loop, unchanged).
2. The native sampler syncs the capture action set and reads
   gaze, both Touch controllers, both 26-joint hands, and the
   FB body joints, all in the session's LOCAL reference space.
3. The Kotlin feed (`CaptureSampler`) converts every pose from
   OpenXR convention (Y-up, −Z forward) to avatar-local (z-up,
   +X facing), solves the torso + arms + legs + hands + gaze,
   and hands one `SolvedFrame` to the frame loop — which keeps
   rendering from the previous pose when a sample fails.

## Native sampler — `app/src/main/cpp/xr_sample.{h,cpp}` + `xr_sample_jni.cpp`

One sampler per session, owned by the session state
(`xr_session.cpp` creates the capture facts at attach and
destroys the capture first in `cleanup_state()`).

**Create (`create_xr_capture`)** — best-effort per source, never
all-or-nothing: a failed source is recorded in the create facts
and sampled invalid, it never fails the create or a frame.

- Its own LOCAL reference space (never the frame module's
  space — the sampler must not disturb the frame loop's
  space, and its lifetime is the capture's, not the frame's).
- An action set `"linkpoint_capture"` with one action per input
  and both hand subactions: gaze pose
  (`/user/eyes_ext/input/gaze_ext/pose`, only when eye gaze
  was enabled at attach), controller grip + aim poses, trigger
  + squeeze values; the Touch interaction profile
  (`/interaction_profiles/oculus/touch_controller`) is
  suggested and the set is attached. Controllers are always
  attempted — no extension gates them; the profile suggestion
  decides whether the runtime answers.
- Hand trackers via `XR_EXT_hand_tracking` entry points
  (resolved through `xrGetInstanceProcAddr`, not loader
  exports) when the extension was enabled.
- Body tracker via `XR_FB_body_tracking` when enabled:
  tries the DEFAULT joint set first, then
  `XR_BODY_JOINT_SET_FULL_BODY_META` on failure. The FB set
  has 70 joints and **no leg joints** — legs stay estimated
  (see the feed rules below).
- A gaze pose action space is created only when eye gaze was
  enabled; otherwise gaze samples invalid and the feed falls
  back to head-gaze.

**Sample (`sample_xr_capture(display_time_ns)`)** — one
`xrSyncActions`, then per source:

- Gaze + controller grip/aim: `xrLocateSpace` against the
  LOCAL space at the display time.
- Hands: `xrLocateHandJointsEXT`, 26 joints each
  (`XR_HAND_JOINT_COUNT_EXT`), position + per-joint
  location flags + wrist orientation.
- Body: `xrLocateBodyJointsFB` into a 70-joint array; the
  sampler keeps the 13 joints the feed needs (see the wire
  table below).

Only a failed `xrSyncActions` fails the whole sample; a
single source failing to locate just samples invalid for
that source.

**Destroy (`destroy_xr_capture`)** — reverse-order cleanup
(body tracker, hand trackers, action spaces, action set);
safe to call when nothing was created.

**JNI wire** (`JniXrSampleBridge`, `NativeXrSample`) —
`String[]` over the JNI, parsed in Kotlin
(`parseNativeSampleCreate` / `parseNativeSample`, garbage
numbers malform the whole sample — a bad field is never
silently treated as a valid pose):

- Create → `String[8]`: `[kind, reason, xrResult,
  eyeCreated, handCreated, bodyCreated, controllersCreated,
  bodyJointSet]`; created flags are `"1"` / `"0"` / `""`
  (`""` = not attempted).
- Destroy → `String[3]`.
- Sample → `String[371]` on success (`SAMPLE_WIRE_FIELD_COUNT`
  = 4 + 8 gaze + 2×18 controllers + 2×109 hands + 105 body),
  `String[4]` `[kind, reason, xrResult, "0"]` on failure.
  Field layout: `[0]` kind, `[1]` reason, `[2]` xrResult,
  `[3]` timestampNs, `[4]` gazeValid, `[5..11]` gaze pose
  (pos 3 + quat 4); per controller (LEFT then RIGHT, 18 each):
  gripValid, grip pose 7, aimValid, aim pose 7, trigger,
  grip; per hand (LEFT then RIGHT, 109 each): valid, 26×(pos
  3 + flags 1; bit0 position valid, bit1 orientation valid),
  wrist orientation 4; body (105): valid + 13×(pos 3 + quat
  4 + valid `"1"`/`"0"`).

  Body joints in wire order (the `JointId` order):
  PELVIS, TORSO, CHEST, NECK, HEAD, COLLAR_LEFT,
  COLLAR_RIGHT, SHOULDER_LEFT, SHOULDER_RIGHT, ELBOW_LEFT,
  ELBOW_RIGHT, WRIST_LEFT, WRIST_RIGHT. Their FB indices are
  pinned in `kSampleBodyJointFbIndices` in `xr_sample.h`
  (spec-stable: HIPS=1, SPINE_MIDDLE=3, CHEST=5, NECK=6,
  HEAD=7, LEFT_SCAPULA=9, RIGHT_SCAPULA=14,
  LEFT_SHOULDER=8, RIGHT_SHOULDER=13, LEFT_ARM_LOWER=11,
  RIGHT_ARM_LOWER=16, LEFT_HAND_WRIST=19,
  RIGHT_HAND_WRIST=45 — `XR_BODY_JOINT_COUNT_FB = 70`).

## Kotlin feed — `CaptureSampler` + `NativeXrSample` + `OneEuroFilter`

`CaptureSampler(nativeSample, shape, gaze filter params)`
owns a `TorsoEstimator`, two `OneEuroFilter`s (gaze yaw +
pitch), and the previous timestamp / head yaw. `sampleFrame`
takes the head pose the frame loop already located
(`headPosition` / `headOrientation` in LOCAL space,
`displayTimeNs`) and **never throws** — a failed sample or a
solver failure is counted (`samplesFailed`) and returns null;
the frame loop renders on from `lastSolved`.

**Convention conversion** (pure, at the feed boundary):
position `(-z, -x, y)`; orientation rebuilt from its forward
(−Z) and up (+Y) axes through the same basis change, so an
identity orientation stays identity and an XR +90° yaw-left
becomes avatar yaw +π/2. This conversion lives here, in the
feed — see the known gap below about the frame loop's own
eye views, which do *not* convert.

**Feed rules** (per solved frame):

- **Head:** the frame loop's head pose, TRACKED, passed
  unfiltered into the torso estimator.
- **Torso + stance legs:** the estimator (ESTIMATED). The FB
  body set has no legs, so legs are always the estimator's
  stance — never a tracked claim.
- **Body overrides:** valid body joints replace the
  estimator's values for those joints, flagged TRACKED.
  An invalid joint falls back to the estimator for that
  joint — never a guess, never a stale tracked value.
- **Arms:** body elbow + wrist when both are valid; else
  `ArmIkSolver` from the hand-wrist target when hand
  tracking is live, else from the controller-grip target;
  else no arm. Elbow positions follow the bone-origin
  convention (the FB `LEFT_ARM_LOWER` position *is* the
  elbow) — see the unverified note below.
- **Hands:** `HandMapper.fromHandTracking` when all 26
  joints are position-valid (TRACKED fingers); else
  `HandMapper.fromControllerCurl` when the grip is live
  (IK_SOLVED curl); else no hand.
- **Gaze:** the gaze pose orientation, converted, gives the
  gaze direction in avatar space, then into head space via
  the head rotation's inverse; yaw = atan2(dir.y, dir.x),
  pitch = asin(dir.z); clamped to ±25° yaw / ±15° pitch
  (`GAZE_MAX_YAW_RAD` / `GAZE_MAX_PITCH_RAD`); One-Euro
  filtered (yaw wrap-aware) with minCutoff 1.0, beta 0.3,
  dCutoff 1.0 — starting values to tune on-device. Invalid
  gaze → `gaze == null`, which is the head-gaze fallback
  (the consumer looks where the head looks). Wrist/hand
  per-joint filtering is **not** in this chunk — it lands
  when a live signal shows jitter worth filtering.

**Wiring** — `QuestVrSession.createCapture()` (requires
`SESSION_RUNNING`; settles the controllers capability:
created → PRESENT, failed → ABSENT, no sampler → leave
as-is) and `destroyCapture()` (called from `endSession()`
before the native end; `reset()` clears the capture fields).
`QuestVrActivity` creates the capture best-effort after
the frame spaces succeed, builds the `CaptureSampler`
when the create is OK, passes it to the `FrameLoop`
(optional `capture` param; sampling runs after the head
pose is built and before `beginFrame`, so the estimator
keeps following the head across skipped frames), and the
status line appends `"Capture live."` or
`"Capture unavailable: <reason>"`. A failed sample never
fails the frame (`framesSampled` / `framesSampleFailed`
counters on the loop).

## Verification (host — no runtime, no headset)

- ProbeHarness section 24 (32 checks): wire count 371 +
  body-joint order; parser good-wire round-trip / failure
  array / short array / garbage number / unknown kind;
  create-parser flags + wrong length + garbage flag;
  One-Euro steady convergence / step partway / reset
  re-seed / wrapped angle across the seam; XR→avatar
  position / identity / 90° yaw; feed head-only (head
  TRACKED, pelvis/legs ESTIMATED, no hands, gaze null);
  controller grip → arm IK (wrist TRACKED at ≈(0.3, 0.3,
  1.2), elbow IK_SOLVED, curl hands IK_SOLVED); tracked
  hands → TRACKED fingers; body → pelvis TRACKED at the
  body value, elbows TRACKED, legs ESTIMATED; invalid body
  joint falls back to the estimator; gaze yaw clamp 25°
  (60° input) and pitch clamp 15° (40° input); failed
  sample counted + previous pose stands; non-finite head
  pose fails safely; `NativeXrSample` guards (sample before
  create, create twice, destroy resets); session
  createCapture controllers PRESENT / ABSENT / null cases +
  requires SESSION_RUNNING + endSession destroys capture +
  reset clears; frame loop with sampler (RENDERED,
  framesSampled 1) and with a failing sampler (RENDERED,
  framesSampleFailed 1).
- Host sample test (`tools/xr_sample_host_test.cpp`, stub +
  real, stock loader): pure facts (26 / 13 / wire 371 /
  body table), attach fails on this VM, create without a
  session is Error (real) / LoaderMissing (stub), sample
  without create is Error / LoaderMissing, destroy
  succeeds, re-create answers the same kind, capture facts
  unknown without attach. The session / swapchain / copy /
  frame / filament host tests now also link `xr_sample.cpp`
  — the session cleanup destroys the capture first.

## Honest gaps (owed, not hidden)

- **Calibration / re-base:** the avatar root is the LOCAL
  origin. There is no calibration step yet (standing vs
  seated, play-space origin vs avatar feet) — a later
  chunk, before any grid egress claims the pose is placed.
- **Layer 1 egress next:** the solved pose goes nowhere
  yet. The next chunk is RegionConnect's AgentUpdate
  extension (solved head/torso at grid rate) + the base
  gaze→LookAt surface (linkpoint-base commonMain first,
  still owed).
- **Gaze-forward assumption:** the gaze pose's forward is
  taken as −Z, like a view pose. That is the OpenXR reading
  of the eye-gaze action; a real Quest Pro run settles it.
- **Elbow bone-origin convention:** the FB
  `LEFT_ARM_LOWER` / `RIGHT_ARM_LOWER` joint positions are
  read as the elbows. If the runtime reports them as
  mid-forearm, the arm solve shifts — verify on-device.
- **XR→SL convention gap (M2 follow-up, pre-existing):**
  the native `locate_xr_views` copies runtime poses
  verbatim (OpenXR Y-up, −Z forward) and the Kotlin side
  treats them as SL z-up (+X forward) — the rig's `eyeView`
  uses forward = rotate(q, +X). The seam asserts SL
  convention throughout. The sampling feed converts at its
  own boundary (above), so the *pose* is right; the frame
  loop's eye views are the unconverted half. The first
  Quest run settles which side of the seam is wrong.
- **Manifest / permission prompt flow + in-viewer toggles:**
  later — the permissions are read live at attach (see
  M3-CAPTURE.md), but the prompt flow and the eye-tracking
  opt-in UI are not in this chunk.
- **One-Euro params are starting values** (gaze only);
  wrist/hand filtering is a follow-up when a live signal
  shows jitter.
- **Nothing here has seen a live signal.** All of the
  above is host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest runs it.
