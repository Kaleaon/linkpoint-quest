# M6 step 497 — face weights never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–496 redacted the login, core
login, crossing, region, login-form,
gaze, face-channel and pose types. The
face weights themselves were still
exposed: `FaceWeights.toString`
(`core/tracking/FaceTracking.kt`)
printed the smile channel verbatim, and
`FaceFrame` (`quest/xr/FaceSampler.kt`)
nested that word, so any log, status
word or bug report interpolating a
sampled face leaked part of the
wearer's expression — against the
feed's own rule that face weights are
never logged or reported, the same
redaction rule as gaze. The raw
`XrFaceSampleFacts`
(`quest/xr/NativeXrFace.kt`) word
carried the weight and confidence
arrays the same way.

## What landed

- `FaceWeights` overrides `toString`
  with the weights standing
  `<redacted>`; validity, source and
  provenance stay.
- `FaceFrame` overrides `toString` with
  weights and confidences standing
  `<redacted>`; the timestamp stays.
- `XrFaceSampleFacts` overrides
  `toString` with both arrays standing
  `<redacted>`; kind, validity, source
  and timestamp stay.
- The fields themselves are untouched,
  so the sampler and the avatar drive
  read the same values as before.
- Shell/core-owned files only, so no
  SEAM entry is owed.

## Verification

Harness section 551, 12 checks: the
weights word hides the smile channel
and stands redacted with provenance
while the values still reach their
fields; the face frame and the raw
sample facts hide weights and
confidences and stand redacted with
their timestamps; the invalid and
neutral words stand redacted; all three
overrides stand in source and the old
smile interpolation is gone. No check
claims a capture ran.

## Landing

Step landed Dec 18, 2026: remote
e96f1f2dd2c0181e88b1c92956df4a4647f4e5f4,
tree 702cc39849559a46f931fff4abe0d45720fd79b0
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run passed the harness (6585 total,
section 551's 12 checks included)
and the Android compile stage, then
the native stage stopped exit 127 —
the NDK r27c tree is gone from this
VM (disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
