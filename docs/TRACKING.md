# Full tracked avatar — design (v0.1, Dec 4, 2026)

Joe's order (Dec 4, 2026): build linkpoint-quest out completely,
with proper arm / body / etc. tracking, and send those poses back
to the grid so others see them. This doc pins the design; the spec
it implements is the quest goal's `files/tracking-spec.md`. Chunk
1 (this doc + the pure-Kotlin core pose package + harness tests)
landed Dec 4, 2026; capture and egress are the following chunks.

## The honesty constraint that shapes everything

Second Life / OpenSim has **no raw bone-streaming surface** for
avatars. There is no protocol message that says "my elbow is
here" and has a stock viewer move an elbow. What other residents
can see is layered (see *Grid egress* below), and this feature
never pretends otherwise: Layer 1 is what the grid natively
carries, Layer 2 only exists between Linkpoint viewers, and
Layer 3 is an approximation for everyone else. A pose this viewer
cannot actually deliver is not described as delivered.

The second honesty rule is **provenance**: every joint in a
solved pose carries a flag saying how its transform was really
determined — `TRACKED` (measured), `IK_SOLVED` (computed by a
solver from tracked inputs), `ESTIMATED` (modelled from other
data), or `DEFAULT` (rest-pose filler). Provenance is never
upgraded: blending takes the weaker flag, IK from an estimated
target caps at ESTIMATED, filling a missing joint forces
DEFAULT. An estimated pelvis wearing a "tracked" label would be
a lie the whole family would then build on.

## Capture sources

All sources are capability-probed with the family's three-state
fact (`PRESENT` / `ABSENT` / `PERMISSION_DENIED` — absent
hardware, a missing extension and a refused permission are
different facts; see `resolveCapability` in the core package and
docs/EYE-TRACKING.md for the eye-tracking instance of the rule).

| Source | Surface | State in core | Drives |
|---|---|---|---|
| Head pose | `xrLocateSpace` VIEW/LOCAL (in the frame loop since M2) | always TRACKED when a session runs | mHead, mNeck; the torso estimator's only input |
| Eye gaze | `XR_EXT_eye_gaze_interaction` (Quest Pro) | probed (M1/M3) | mEyeLeft/mEyeRight + LookAt — docs/EYE-TRACKING.md |
| Controllers | action spaces, grip/aim per hand | `TrackingCapabilities.controllers` | wrist targets for arm IK; trigger/grip finger-curl fallback |
| Hand tracking | `XR_EXT_hand_tracking`, 26 joints/hand | `TrackingCapabilities.handTracking` | wrist + all finger bones directly |
| Body tracking | Meta body-tracking extension / Movement SDK where offered (Quest 3/Pro class) | `TrackingCapabilities.bodyTracking` | full Bento body joints directly |
| Face tracking | Quest Pro | M5 evaluation, same privacy rules | (later — not this feature's founding scope) |

Capture enablement landed at session attach Dec 4, 2026
(docs/M3-CAPTURE.md): the attach instance enables the capture
extensions the runtime offers and resolves the three-state
capabilities — the core model below is what the capture feeds.
The per-frame sampling that actually reads the sources is the
next chunk.

## The pose model — `app.linkpoint.core.tracking`

Pure Kotlin, no Android imports, beside `core/xr`. It reuses the
vendored scene math (`Vec3` / `Quat` from
`app.linkpoint.core.scene`) — no new math types; the extra
quaternion helpers (`quatFromTo`, `aimRotation`, slerp, yaw /
pitch extraction) are functions over the vendored types.

Space: avatar-local, z-up, +X facing, +Y the avatar's left,
origin at the pelvis rest position with the floor at z = 0.
Lengths in metres.

- **`TrackedPose`** — one timestamped snapshot: a map of
  `JointId → JointPose` (pelvis, torso, chest, neck, head,
  collars, shoulders, elbows, wrists, hips, knees, ankles — each
  `JointId` carries its Bento bone name) plus optional per-hand
  `HandPose`s. Missing joints are absent, not faked;
  `fillMissing` completes a skeleton from the rest pose and
  forces those joints to DEFAULT. `smoothedFrom` blends toward
  the previous snapshot with provenance weakening (see above).
- **`AvatarShape`** — the shape parameters that move joints:
  height, shoulder width, arm segment lengths, hip width, leg
  segment lengths, spine spans. IK clamps and torso heights are
  computed from the avatar's own proportions, never a fixed
  skeleton.
- **`TwoBoneIk`** — the analytic two-bone solver (law of
  cosines, pole-directed bend, honest clamping: an out-of-reach
  target is clamped onto the reachable sphere and
  `reachedTarget` says so). Arms and stance legs share it.
- **`ArmIkSolver`** — shoulder placed by the torso (pose and
  provenance pass through untouched), wrist target from a
  controller grip space or hand tracking, elbow solved. The
  default pole (down, back, slightly out, rotated by the chest)
  is `ArmIkSolver.defaultPole`.
- **`TorsoEstimator`** — the no-body-tracking body: pelvis
  height from head height minus the head→pelvis drop (a lowered
  head is a crouch, clamped so legs never over-extend), pelvis
  trailing the head's XY at 85%, chest lean from a damped share
  of head pitch plus a crouch hunch, and **body yaw following
  head yaw with a first-order lag** (~0.35 s) that untwists
  several times faster past ~50° of twist or during a fast head
  swing. Stance legs: ankles planted under the hips, knees
  solved forward by the same two-bone chain, ankles sliding
  back in a deep crouch. Everything it emits is ESTIMATED; the
  head passes through TRACKED.
- **`HandMapper`** — 26-joint hand tracking → Bento finger
  bones (`mHand<Finger><segment><Side>`, fifteen per hand plus
  fingertip poses): each bone's rotation is the measured bend
  at its joint (direction change between the segments either
  side), TRACKED. Controller fallback: a template hand solved
  by forward kinematics — index follows the trigger, the rest
  follow the grip, thumb at 70% of grip — IK_SOLVED, and never
  presented as tracking.
- **With body tracking** (a later capture chunk): joints pass
  through with retargeting onto the avatar's proportions and
  keep TRACKED. The retarget is a shell/capture concern; the
  model's job is that nothing in the pipeline relabels them.

Smoothing: per-joint exponential blending lives on
`JointPose.smoothedToward` / `TrackedPose.smoothedFrom` today.
The spec's One-Euro filtering (and its ≤1 frame of added lag at
72 Hz, saccade-preserving for eyes per EYE-TRACKING.md) lands
with the capture chunk that first has a live signal to filter;
throttle + interpolation for egress are owned by this package,
not per-shell, when Layer 2 lands.

## Hand-joint → Bento mapping (the table the mapper implements)

XR_EXT_hand_tracking chain per finger (metacarpal, proximal,
intermediate, distal, tip; the thumb has no intermediate —
metacarpal, proximal, distal, tip):

| Bento bone | Sits at XR joint | Bend measured across |
|---|---|---|
| mHand<Finger>1 | proximal | metacarpal→proximal vs proximal→next |
| mHand<Finger>2 | intermediate (fingers) / distal (thumb) | proximal→next vs next→following |
| mHand<Finger>3 | distal (fingers) | intermediate→distal vs distal→tip |
| mHandThumb3 | thumb tip | no joint beyond it — no measured bend (identity) |

The four fingers follow the uniform pattern in the first three
rows; the thumb's shorter chain gives it two measured bends and
a third bone carried at the tip. The fingertip pose of each
finger sits at the XR tip joint with the last measured bend.

## Grid egress — layered, as the protocol actually allows

1. **Layer 1 — native, next chunk.** `AgentUpdate` (body + head
   rotation) already goes out on RegionConnect's idle loop; it
   gets extended to carry the solved torso/head at grid rate,
   and the LookAt target rides the base gaze→LookAt surface
   (lands in linkpoint-base first, shared with eye tracking —
   still owed). Every viewer on the grid sees this layer: your
   avatar turns its body and head the way you do. Arms and
   fingers are *not* in this layer; the protocol has nowhere
   to put them.
2. **Layer 2 — Linkpoint ↔ Linkpoint.** The full `TrackedPose`
   stream (with provenance) between Linkpoint viewers — quest,
   android, pc, … — over a core-owned channel (cap or circuit
   message extension) that **lands in linkpoint-base first** per
   the family rule, throttled to ~20 Hz with delta compression;
   receivers apply the pose directly to the avatar's Bento
   skeleton. Stock viewers simply don't see this layer, and the
   UI must never imply they do.
3. **Layer 3 — stock-viewer approximation, Joe's call, later.**
   Quantize the pose stream into short procedural animation
   assets (chunked, looped, ~2–5 s segments), upload and play
   them, so stock viewers see approximate arm/body movement.
   The bandwidth/latency cost gets documented before anything
   is built; it is built only if Joe decides it's worth it
   after Layer 2 works.

## Privacy (mirrors docs/EYE-TRACKING.md — part of the feature)

1. **Opt-in, twice over** for each capture class: the Horizon
   OS permission AND an in-viewer toggle, default **off**
   (matching the eye-tracking open question for Joe). Either
   one off = no capture of that class, at all.
2. **Visible state:** a persistent, glanceable indicator while
   any body/hand tracking is live — the recording-light rule.
3. **Local solving only:** poses are solved on-device. What
   leaves the headset is what the egress layers above define —
   Layer 1's ordinary agent state, and Layer 2's pose stream
   to Linkpoint viewers when that layer is on. Raw capture
   samples are never transmitted as themselves, never stored.
4. **Never logged, never reported:** pose data is treated like
   credentials by diagnostics — it does not appear in logs,
   bug reports or the diagnostics queue, in any form.
5. **Off means off:** disabling stops capture the same frame,
   drops any in-flight sample, and the avatar falls back to
   the estimated/controller paths (flagged as what they are).
6. **No inference features:** no pose analytics, no movement
   history, no attention anything — none of that is built, in
   any milestone.

## Status / what's owed

- **Landed (chunk 1+2, Dec 4, 2026):** this doc; the core pose
  package (`TrackingTypes`, `TrackingMath`, `TwoBoneIk`,
  `TorsoEstimator`, `HandMapper`); host harness tests
  (ProbeHarness section 22: IK reach/clamp, torso crouch/yaw,
  provenance never-upgrade, finger-mapper extremes).
- **Landed (chunk 3, Dec 4, 2026 — docs/M3-CAPTURE.md):** capture
  seams at session attach — the attach instance enables the
  capture extensions the runtime offers (eye gaze / hand /
  body), reads each one's system-properties support flag, and
  resolves the three-state `TrackingCapabilities` from the
  headset model + attach facts + OS permissions (ProbeHarness
  section 23). Controllers stay ABSENT-unknown until the
  action-set chunk.
- **Landed (Dec 4, 2026 — docs/M3-SAMPLING.md):** per-frame
  capture sampling — action sets / hand trackers / eye-gaze +
  body spaces feeding the core solver per frame, One-Euro gaze
  filtering (yaw ±25° / pitch ±15°), body-tracked joints passing
  through flagged TRACKED, controllers probed via the Touch
  interaction profile (ProbeHarness section 24).
- **Landed (Dec 4, 2026 — docs/M3-EGRESS-LAYER1.md):** grid
  egress Layer 1, shell half — `PoseAgentUpdate` carries the
  solved head/torso in AgentUpdate at grid rate, `RegionConnect`
  pose source (`frameLoop?.lastSolved`), harness section 25. The
  LookAt half is still blocked on the base gaze→LookAt surface
  (see that doc).
- **Landed (Dec 4, 2026 — docs/M3-LOCAL-DRIVE.md):**
  the local avatar drive — `LocalAvatarDrive` maps each solved
  frame to the wearer's own Bento bones (parent-relative
  rotations, gaze eye bones re-clamped ±25°/±15°, finger bends
  passed through with provenance), wired into the frame loop
  (`FrameLoop.lastDriven`, a drive failure never fails the
  frame) with a status-line readout; the avatar mesh that draws
  the driven bones is the follow-up chunk. The drive also fixed
  `HandMapper.fromControllerCurl` (finger bones stored the
  wrist-relative world rotation instead of the per-joint bend
  its docstring promised).
- **Owed:** avatar mesh rendering from the driven bones; Layer
  2 (base surface first); Layer 3 decision for Joe. Everything
  remains UNVERIFIED-ON-DEVICE until a real Quest (and, for
  body tracking, a Quest 3/Pro-class headset) runs it.
