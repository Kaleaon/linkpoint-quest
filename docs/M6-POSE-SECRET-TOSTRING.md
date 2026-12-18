# M6 step 496 — pose values never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–495 redacted the login, core
login, crossing, region, login-form,
gaze and face types. The solved pose
types were still exposed. `JointPose`
(`core/tracking/TrackingTypes.kt`) is a
data class whose generated toString
printed its position and rotation
verbatim — and `TrackedPose`, `HandPose`,
`ArmPose` and `TorsoPose` all nest it, so
any log, status word or bug report
interpolating a solved pose leaked the
wearer's body pose, against
docs/TRACKING.md: pose data is never
logged or reported, treated like
credentials. `BoneDrive` and
`LocalAvatarPose`
(`quest/xr/LocalAvatarDrive.kt`) printed
the driven bone rotations and the pelvis
placement the same way.

## What landed

- `JointPose` overrides `toString` with
  position and rotation standing
  `<redacted>`; the provenance, which is
  not pose data, stays, and every nested
  pose word hides its joints with it.
- `BoneDrive` overrides `toString` with
  its rotation standing `<redacted>`;
  the provenance stays.
- `LocalAvatarPose` overrides `toString`
  with the bone map and root transform
  standing `<redacted>`; the live flags
  and timestamp stay.
- The fields themselves are untouched,
  so the drive, the scene and the egress
  read the same values as before.
- Shell/core-owned files only, so no
  SEAM entry is owed.

## Verification

Harness section 550, 12 checks: the joint
word hides the transform and stands
redacted with provenance while the values
still reach their fields; a tracked pose
and a hand pose hide the nested joint;
the bone word hides its rotation and
stands redacted; the driven pose word
hides bones and root while its flags and
timestamp stay and its values still reach
their fields; all three overrides stand
in source. No check claims a capture ran.

## Landing

Step landed Dec 18, 2026: remote
4294ec4fceeaa8ce6d5d917bdcbc838ba223a00e,
tree 5f0e45c1e392c141795af782eee54265a49b9a7d
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run passed the harness (6573 total,
section 550's 12 checks included)
and the Android compile stage, then
the native stage stopped exit 127 —
the NDK r27c tree is gone from this
VM (disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
