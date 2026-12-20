# M6 step 548 — capture sampler quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Steps 542–547 gave the capture indicator, the panel
pointer, panel placement, rig placement, the touch
ray, and the local avatar drive the
degenerate-quaternion rule. `CaptureSampler`
(`CaptureSampler.kt`, the native sample + head pose
→ solved `TrackedPose` feed) still converted every
sampled orientation through the trunk's
`normalizedQuat` in `xrOrientationToAvatarLocal`:

- A zero, under-floor, or non-finite orientation
  became an invented identity: a zero head solved a
  forward-facing body, a zero body joint overrode
  the estimator at TRACKED provenance, a zero wrist
  or grip claimed a tracked hand/arm, and a
  valid-flagged zero gaze claimed tracked eyes
  looking straight ahead — never faked
  (docs/EYE-TRACKING.md).
- A huge finite entry (1e30, 1e200) overflowed the
  Float norm to infinity; every component divided
  by infinity, so the converted rotation was a zero
  quaternion.
- The hand sample's `wristOrientationValid` flag
  was ignored outright: an invalid-flagged wrist
  orientation drove the hand and the arm IK target
  as tracked.

## The change

Shell-owned only (`CaptureSampler.kt`, reusing the
step-543 normaliser and norm floor from
`PanelPointer.kt` — same package, the coupling
steps 544–547 already took); no trunk file touched,
no SEAM entry owed.

- `xrOrientationToAvatarLocal` returns `Quat?`:
  null when the quaternion names no rotation
  (zero / under-floor / non-finite / wrong size).
  A non-unit quaternion is normalised in Double,
  huge finite entries included. A unit quaternion
  converts exactly as before.
- A degenerate head orientation fails the sample
  (counted, previous pose stands) — no invented
  facing.
- A degenerate body-joint orientation keeps the
  estimator's joint, exactly like an invalid joint.
- A degenerate or invalid-flagged wrist
  orientation falls back to the controller grip;
  a degenerate grip leaves the hand absent and the
  arm wrist unsolved (fillMissing DEFAULT later),
  never tracked.
- A degenerate gaze orientation is no gaze: the
  head-gaze fallback, filters untouched. Gaze
  values are never logged; the redacted
  `toString`s are untouched.

## Verification

Harness section 602, 8 checks: degenerate
orientations convert to null; scaled (×2, ×0.25)
and huge (1e200) orientations convert as the unit
one; a zero head orientation fails the sample and
identity then solves; a valid-flagged zero gaze is
head-gaze fallback while identity gaze stands; a
zero body pelvis orientation keeps the estimator
while identity is TRACKED; a zero or
invalid-flagged wrist falls back to the grip; zero
wrist + zero grip leave hand and wrist absent; a
huge finite grip orientation still drives the hand
at TRACKED provenance.

## Still owed

First run on a Quest. Sampled positions are the
next named chunk (non-finite / past-Float-range
positions still convert unchecked). HOME/reload
and Asset Blacklist only if Joe wants them; DRM
preparation not taken.

## Landing

Remote 4cefa5cf9dd3adbfba682a95c73cfc221e94750a (tree
cef0af934586210c8006b42ba8df0571f579a904, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 602, 8 checks, 7114 total; fixed verify.sh
runs 1–2 hit only pre-existing timing flakes (section 602
passing both), run 3 harness PASS + Android compile
passed, native exit 127 (NDK gone, standing).
