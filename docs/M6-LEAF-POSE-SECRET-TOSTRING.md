# M6 step 532 — leaf pose secret toString

UNVERIFIED-ON-DEVICE.

## Survey

Step 518 redacted the capture parents
whole — controller / hand / body sample,
sample facts, head pose, located views —
but the leaf pose types they nest were
left plain data classes with generated
toStrings: `XrSamplePose` (the gaze pose
itself, and each controller's grip / aim
pose), `XrHandJointSample`,
`XrBodyJointSample`, `StereoEyePose`,
`StereoEyeFrame` / `StereoFrame` (the
lookAt view and projection carry where
the wearer's head stands), and
`XrFrameQuadLayer` (the panel pose is
placed in front of the wearer's head, so
it carries the head pose). Any log,
status word or bug report interpolating
one of those values directly named the
wearer's gaze / hand / body / head pose,
against docs/EYE-TRACKING.md and
docs/TRACKING.md: capture data is never
logged or reported, treated like
credentials. The parents hiding them
whole did not cover a direct word.

Shell-owned files only
(`quest/xr/NativeXrSample.kt`,
`quest/xr/StereoFrame.kt`,
`quest/xr/NativeXrFrame.kt`), so no SEAM
entry is owed; no vendored trunk type is
touched.

## Change

- Seven types now override toString
  redacted: positions, orientations, the
  lookAt view and the projection stand
  `<redacted>`; validity flags, eye,
  viewport, image index, panel size,
  display time and render scale stay for
  diagnosis. Fields are untouched, so
  the sampler, driver and frame loop
  read the same values as before.
- The step-518 / step-519 harness
  override counts move with the new
  words (NativeXrSample 5 → 8,
  StereoFrame 1 → 4, NativeXrFrame
  5 → 6).
- Judged public, left alone:
  `StereoViewport` (a pixel rectangle),
  the vendored trunk `XrCameraRig
  .EyeView` / `XrFov` (trunk-owned; the
  shell word redacts the view whole
  rather than nesting it), enums, and
  the id/flag-only arm and tap words
  the survey re-checked (friend / group
  / inventory arms carry ids and armed
  flags only; fixed viewer labels such
  as group-power and keyboard-key words
  carry no wearer data).

## Verification

Harness section 586, 8 checks: sample
pose, hand joint, body joint and eye
pose words hide their values with
validity kept and fields intact; eye
frame hides view/projection with eye
and viewport kept; stereo frame hides
both eyes with display time and scale
kept; quad layer hides the panel pose
with image index and size kept; all
seven overrides stand in source. No
check claims a capture ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
995ba6d5fe7736c1abc44c6107398dff14c1248c,
tree 5886b2dd9c53f448aad1bb4aaf6c5b214cffa172
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: first fixed
verify.sh run failed harness compile
on a quoting slip in the new
compile-list entry (fixed); the
rerun was interrupted by a runtime
restart with no result; the clean
rerun passed the harness all PASS
(section 586 included) + Android
compile, native exit 127 (NDK gone).
