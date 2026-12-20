# M6 step 549 — capture sampler position

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 548 gave the capture sampler's sampled
orientations the degenerate-quaternion rule and
named the sampled positions next.
`xrPositionToAvatarLocal` (`CaptureSampler.kt`,
the native sample + head pose → solved
`TrackedPose` feed) converted every position with
an unchecked Double → Float narrowing:

- A wrong-size position threw (counted as a
  solver failure, but a body/hand sample should
  degrade, not fail the frame).
- A non-finite entry became a NaN/Infinity `Vec3`
  claimed at TRACKED provenance: a body joint
  overrode the estimator, a wrist/grip target
  drove the arm IK, hand joints claimed a tracked
  hand — never faked (docs/TRACKING.md).
- A huge finite entry (1e300, finite in Double,
  past Float range) narrowed to Infinity the same
  way; in the head position it fed Infinity into
  the torso estimator, because `sampleFrame` only
  checked Double finiteness.

## The change

Shell-owned only (`CaptureSampler.kt`); no trunk
file touched, no SEAM entry owed.

- `xrPositionToAvatarLocal` returns `Vec3?`: null
  when the position names no place (wrong size /
  non-finite / any component past Float range).
  An ordinary position converts exactly as before,
  Float-boundary values included.
- A degenerate head position fails the sample
  (counted, previous pose stands) — no invented
  place, no Infinity into the estimator.
- A degenerate body-joint position keeps the
  estimator's joint, exactly like an invalid joint.
- A degenerate wrist-joint position falls back to
  the controller grip; a degenerate grip position
  leaves the hand absent and the arm wrist
  unsolved (fillMissing DEFAULT later), never
  tracked.
- Hand tracking requires every joint position to
  convert; one degenerate joint falls back to the
  controller curl — never a partial tracked hand.

## Verification

Harness section 603, 8 checks: degenerate
positions (wrong size, NaN, ±Infinity, ±1e300)
convert to null; ordinary and Float-boundary
positions convert exactly; a huge finite head
position fails the sample and a normal one then
solves; a huge body pelvis position keeps the
estimator while a normal one is TRACKED; a
degenerate wrist-joint position falls back to the
grip; a degenerate grip position leaves hand and
wrist absent; one degenerate finger joint is
never a partial hand (hand absent with no grip
fallback, wrist still TRACKED); a large in-range
(1e18) grip position still drives the hand at
TRACKED provenance.

## Still owed

First run on a Quest. StereoFrustum infinite
planes are the next named chunk (a tiny positive
`m[0]`/`m[5]` or a huge centre term overflows
the recovered planes to Infinity, and the
empty-frustum check passes them). HOME/reload
and Asset Blacklist only if Joe wants them; DRM
preparation not taken.

## Landing

Remote be34465efd4f89f94c5fc3fbca6019898937d7d2 (tree
7efd4fc460b5351c62d2fc46f9c2aba1ea325f34, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 603, 8 checks, 7122 total; fixed verify.sh
harness PASS + Android compile passed, native exit 127
(NDK gone, standing).
