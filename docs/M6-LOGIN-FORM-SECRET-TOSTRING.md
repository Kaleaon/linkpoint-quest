# M6 step 494 — login form secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–493 redacted the login, core
login, crossing and region types. The
snapshot the VR login panel draws from
was still exposed: `LoginFormState`
(`quest/xr/LoginFormPixels.kt`), the data
class holding the live form's fields,
whose own doc says the password is the
real password, the rasterizer draws only
squares, and the state is never logged —
yet its generated toString printed the
password and the MFA code verbatim. Any
log, status word or bug report
interpolating a snapshot (the activity
holds one, and a copy per frame for the
pixel cache) leaked both. Surveying the
remaining password/mfa fields in the
tree, the only others are
`QuestLoginRequest` (step 490) and the
vendored `LoginRequest` (step 491), both
already redacted.

## What landed

- `LoginFormState` overrides `toString`
  with the password and MFA code standing
  `<redacted>`; username, grid, start,
  toggles, focus, hover, status and
  cursors stay for diagnosis, and every
  field itself is untouched, so the
  rasterizer and the login path read the
  same values as before.
- Shell-owned file only, so no SEAM entry
  is owed.

## Verification

Harness section 548, 10 checks: the form
word hides the password and the MFA code
and stands both redacted while keeping
username, grid and status; the secrets
still reach their fields; a copy hides
them too; the empty form stands
redacted; the override and both
redactions stand in source; the other
password fields stand in the already-
redacted family. No check claims a login
ran.

## Landing

Step landed Dec 18, 2026: remote
07a1018b9925fb5a2106bdb894c81843f01b7641,
tree 80cb4f6d90408face046a370b974c294b9fae97f
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: the
first run passed section 548's 10
checks but one unrelated connect
check failed (the timing-flake
class step 488 recorded); the
second run passed the harness
(6551 total, section 548's 10
checks included) and the Android
compile stage, then the native
stage stopped exit 127 — the NDK
r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches
no native code, so the stages
covering it passed; the native
check is owed once an NDK stands
again.
UNVERIFIED-ON-DEVICE.
