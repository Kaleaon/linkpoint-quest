# M6 step 533 — tracking pose secret toString

UNVERIFIED-ON-DEVICE.

## Survey

Step 496 redacted `JointPose` itself,
but the core tracking pose containers
still used generated toStrings.
`TwoBoneResult` printed its root, the
solved elbow / knee and the clamped
wrist / ankle target whole through the
vendored `Vec3` word. `ArmPose`,
`HandPose`, `TrackedPose` and
`TorsoEstimator.TorsoPose` nested their
joint words whole — redacted inside,
but the container word still named the
skeleton's shape joint by joint, and
the torso word also printed the
wearer's body yaw and crouch verbatim.
`AvatarKinematics.ProxyPart` printed
its centre, rotation and scale whole
(a limb's scale carries its solved
length), and `PoseCalibration` printed
the offset verbatim — the wearer's
facing at the CALIBRATE tap. Any log,
status word or bug report interpolating
one of those values directly named the
wearer's pose, against docs/TRACKING.md
and docs/EYE-TRACKING.md: capture data
is never logged or reported, treated
like credentials.

Shell/core-owned files only
(`core/tracking/TrackingTypes.kt`,
`TwoBoneIk.kt`, `HandMapper.kt`,
`TorsoEstimator.kt`,
`AvatarKinematics.kt`,
`PoseCalibration.kt`); docs/SEAM.md
pins none of them, so no SEAM entry is
owed, and no vendored trunk type is
touched.

## Change

- Seven types now override toString
  redacted: positions, joints, body yaw,
  crouch, the proxy transform and the
  calibration offset stand `<redacted>`
  (joints behind their counts, hands
  behind their presence); reach flags,
  clamped distance, side, timestamp,
  part kind and calibration-set stay for
  diagnosis. Fields are untouched, so
  the solvers, sampler and egress read
  the same values as before.
- The step-496 harness checks that read
  the nested joint word through the
  tracked / hand containers now read
  the count / redacted wrist instead.
- Judged public, left alone:
  `TrackingCapabilities` (capability
  enums), `CaptureToggles` (documented
  safe to print), `AvatarShape`
  (grid-visible shape parameters),
  `BridgedPose` (its `AvatarPose` is a
  plain class with identity toString;
  height scale is public), `FingerBone`
  (finger + segment only), and the
  vendored `Vec3` / `Quat` themselves
  (trunk-owned; the container words
  redact around them).

## Verification

Harness section 587, 8 checks: two-bone
word hides its positions with reach and
clamped distance kept; arm word hides
its joints with the reach flag kept;
hand word keeps side and counts;
tracked word keeps timestamp, joint
count and hand presence; torso word
hides joints, yaw and crouch; proxy
part hides its transform with kind
kept; calibration hides the facing
with isSet kept (capabilities spot-
checked public); all seven overrides
stand in source. Fields intact
throughout. No check claims a capture
ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
a5c949faf584ce9d13c0bfe80a20255d6c4bbdd8,
tree 85865c69396b3d284663061a3025c02f4955e2dc
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: first two fixed
verify.sh runs passed section 587 but
failed the async texture-fetcher
connect check under load (load ~7 on
the shared cell; unrelated to this
change); the third run passed the
harness all PASS (section 587
included) + Android compile, native
exit 127 (NDK gone).
