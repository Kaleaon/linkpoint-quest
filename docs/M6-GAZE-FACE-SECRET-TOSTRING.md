# M6 step 495 — gaze and face values never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–494 redacted the login, core
login, crossing, region and login-form
types. The capture types were still
exposed. `GazePose`
(`quest/xr/CaptureSampler.kt`) is a data
class whose generated toString printed
the clamped gaze yaw and pitch verbatim,
and `SolvedFrame` nests it, so any log,
status word or bug report interpolating
a solved frame leaked where the wearer
was looking — against
docs/EYE-TRACKING.md: gaze is never
logged or reported, redacted like
credentials. `FaceExpressionState`
(`core/tracking/FaceTracking.kt`) is a
data class whose generated toString
printed all eight expression channels,
against that file's own rule that face
weights are never logged or reported —
the same redaction rule as gaze. The
array-carrying neighbours leak no values
through toString (`FaceWeights` is a
plain class and the sample facts carry
arrays, which print identity, not
contents), so they are left alone.

## What landed

- `GazePose` overrides `toString` with
  yaw and pitch standing `<redacted>`;
  the fields themselves are untouched, so
  the eye-bone drive and the egress read
  the same values as before, and a nested
  `SolvedFrame` word hides the gaze with
  it.
- `FaceExpressionState` overrides
  `toString` with every channel standing
  `<redacted>`; the fields are untouched,
  so the avatar drive reads the same
  values as before.
- Shell/core-owned files only, so no
  SEAM entry is owed.

## Verification

Harness section 549, 10 checks: the gaze
word hides yaw and pitch and stands both
redacted while the values still reach
their fields; a copy hides them too; a
solved frame's word hides the nested
gaze; the face word hides every channel
and stands them redacted while the
values still reach their fields; the
neutral face stands redacted; both
overrides stand in source. No check
claims a capture ran.

## Landing

Step landed Dec 18, 2026: remote
5e004bf1829a513a93ffcbb0f4475d46cd9587c4,
tree cd2d4ec6dc8cecf9cbed46cb42e09be2b35ac617
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run passed the harness (6561 total,
section 549's 10 checks included)
and the Android compile stage, then
the native stage stopped exit 127 —
the NDK r27c tree is gone from this
VM (disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
