# M5 face-tracking evaluation, part 3 — the avatar face drive (landed Dec 5, 2026)

The third M5 chunk: the wearer's face moves now — the smoothed
face frame becomes Bento facial bones in the driven pose, and
the skinned system body wears them (the bridge composes any bone
in the driven map onto the rig, face bones included). Blink joins
the eye-bone drive, which is what EYE-TRACKING.md promised for
M5: the lid bones rotate from the same face frame that drives
the gaze eye bones, in the same drive call. Everything remains
UNVERIFIED-ON-DEVICE until a real Quest Pro runs it.

## What it does per frame, in order

1. The frame loop locates the head pose (M2 frame loop, unchanged).
2. The capture sampler solves the body pose (M3 sampling, unchanged).
3. The face sampler reads the face tracker at the same predicted
   display time and smooths one face frame from the weights
   (M5 step 2, unchanged).
4. The drive (new step 6d, after the face sample) turns the solved
   frame + the fresh face frame into the wearer's Bento bones —
   body bones from the pose, eye bones from gaze, facial bones
   from the face weights — and the scene draws the local avatar
   from that one map.

## The drive — `core/tracking/FaceDrive.kt`

Pure Kotlin, no Android imports. `FaceDrive.driveFace(weights,
confidences)` is a stateless function over one `FaceWeights` +
the frame's two region confidences (lower face [0], upper face
[1]). It returns the facial bone rotations keyed by Bento name;
the local avatar drive merges them into its bone map, and the
bridge (`AvatarPoseBridge`) composes them onto the rig — no new
wiring was needed in the scene, because the bridge already
composes any bone in the map.

**Mapping** (all parent-relative rotations; all max angles are
starting values to tune on-device, like the sampler's smoothing
alpha — a live face shows whether a smile reads or a blink
slams):

| Signal | Bones | Motion (max at weight 1) |
|---|---|---|
| Brow raise | `mFaceEyebrowInner/Center/Outer` L+R | pitch up 12° / 10° / 8° |
| Brow lower | same three | pitch down 8° |
| Eyes closed (blink) | `mFaceEyeLidUpper` L+R | pitch down 18° |
| Eyes closed (blink) | `mFaceEyeLidLower` L+R | pitch up 8° |
| Lid tightener | upper lids | +6° closure |
| Upper lid raiser | upper lids | −8° closure (net clamped 0..25°) |
| Jaw drop | `mFaceJaw` | pitch down 25° (chin down/back) |
| Jaw thrust | `mFaceJaw` | pitch up 8° |
| Jaw sideways L/R | `mFaceJaw` | yaw ±10° |
| Smile | `mFaceLipCorner` L+R | roll ±15° (up and out) |
| Lip pucker | lip corners + lip centres | roll ∓10°, centres ±4° |
| Lip-corner depressor | lip corners | roll down 10° |
| Cheek puff | `mFaceCheekUpper/Lower` L+R | roll outward 8° |
| Chin raiser | `mFaceChin` | pitch up 6° |
| Nose wrinkler | `mFaceNose` L+R | roll inward 6° |
| Upper lip raiser | `mFaceLipUpper*` | pitch up 8° |
| Lower lip depressor | `mFaceLipLower*` | pitch down 8° |
| Tongue out | `mFaceTongueBase` / `mFaceTongueTip` | pitch down 15° / 10° |

Axes are rig space (+X forward, +Y left, +Z up): pitch is
about +Y (+ tips +X up), yaw about +Z (+ turns +X toward +Y),
roll about +X (+ takes +Y toward +Z). The signs were derived
from those definitions against the rig's rest offsets — a live
Quest Pro proves whether a brow rises or a jaw opens the right
way round; the harness pins the mapping, the device proves the
sign.

**What is not here:** the drive only rotates bones — it never
morphs the mesh. The system body has no facial blendshapes, so
a smile is lid / lip / jaw / cheek bone motion, not a morph
target; a worn mesh attachment with its own morphs is a later
chunk. The tongue weights beyond `TONGUE_OUT`, the lip
funneler / sucker / tightener / stretcher weights, and the
`LIPS_TOWARD` weight have no bone mapping yet — they are read
by nothing, which the harness does not need to pin because the
drive's channel table is explicit about what it consumes.

**Identity is omission:** a bone whose rotation is identity is
left out of the map, never emitted as a no-op — a neutral face
drives no bones, and the status line's bone count only grows
for a face that actually moves.

## Privacy — the same family as eye tracking

- The drive only runs on a **valid, visual, TRACKED** frame.
  An invalid frame, an audio source, or a DEFAULT-provenance
  frame drives nothing — the face stays neutral, never guessed.
  A short confidences array gates its region to zero.
- The **eye-look weights are not gaze** (docs/M5-FACE-TRACKING.md):
  no bone here reads them; a harness check pins it at the drive
  level too. The lid weights are face data, not gaze data — that
  is why blink lives here and gaze stays in the M3 path.
- Weights are consumed immediately and never stored beyond the
  frame that smooths them; they are never logged or reported —
  the same redaction rule as gaze (EYE-TRACKING.md rule 5).
- The in-viewer toggle landed Dec 5, 2026 (docs/M5-CAPTURE-TOGGLE.md):
  the face drive now runs only when the face toggle is on and
  face tracking is PRESENT; the eye drive is gated the same way
  by the eye toggle. The default is all off (Joe's open question
  #1 — he still rules on the default). The live indicator is the
  capture view on the login panel plus the status line's "Face
  live." / "Face off (toggle)." + the driven bone count, which
  includes the facial bones.

## Confidence gating

Each region's angles scale linearly with its confidence, so a
region the runtime is unsure about fades toward neutral instead
of snapping or freezing — upper-face confidence gates the brows
and lids, lower-face confidence gates the jaw, lips, cheeks and
tongue. At confidence 0 the region is neutral; at 1 it is full.

## Wiring

- `LocalAvatarDrive.drive(frame, face, toggles = CaptureToggles.ALL_ON)`
  takes the optional face frame (default null — every existing
  caller is unchanged) and merges the facial bones only when the
  face toggle is on; `LocalAvatarPose.faceDriven` reports
  whether a face frame drove bones this drive.
- `FrameLoop` drives after the face sample now (new step 6d):
  the capture sample still runs first (6b), the face sample
  second (6c), and the drive third — so the driven pose uses the
  fresh face, not last frame's. A failed face sample still never
  fails the frame: the drive runs with the previous face (or no
  face), the body still drives, and the face stays neutral.
- The activity change landed with the toggle (Dec 5, 2026 —
  docs/M5-CAPTURE-TOGGLE.md): the capture view on the login panel
  is the live indicator, and the status line's "Face live." now
  means the sampler exists *and* the face toggle is effectively
  on ("Face off (toggle)." otherwise).

## Verification (host — no runtime, no headset)

- ProbeHarness section 42 (21 checks): neutral drives nothing;
  jaw drop −25°, blink −18°/+8°, smile rolls opposite ±15°,
  brow raise +12° / lower −8°, jaw sideways yaw +10°, tongue
  out −15°/−10°, eye-look moves nothing, upper / lower
  confidence zero gates its region, half confidence halves the
  jaw angle, invalid / DEFAULT / audio frames drive nothing,
  short confidences gate to zero, the drive merges facial bones
  with `faceDriven`, no face frame drives no face bones, the
  frame loop drives the face the same frame it was sampled
  (jaw −22.5° at 0.9 lower confidence), a failing face sampler
  still drives the body with a neutral face, and the driven face
  bones reach the skinned mesh pose through the bridge.
- Android compile clean + NDK compile clean (real + stub).

## Honest gaps (owed, not hidden)

- **The toggle is built; the default is still Joe's call.**
  Default off is proposed (SCOPE.md open question #1, shared
  with eye tracking) and implemented — until he rules, the drive
  runs only when the wearer turns the face toggle on.
- **Signs are pinned, not proven.** Every rotation sign was
  derived from the rig-space definitions, not observed on a
  headset. A Quest Pro run may flip a brow, a lid, or the jaw —
  the max-angle table is the place to correct it.
- **No morphs.** Bone rotation only; blendshape-driven faces on
  worn mesh attachments are a later chunk.
- **Social (the other half of M5) is not started.** Presence,
  nameplates and the face-driven social cues in-world are
  separate chunks after the face pipeline proves out.
- **Nothing here has seen a live signal.** All of the above is
  host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest Pro runs it.
