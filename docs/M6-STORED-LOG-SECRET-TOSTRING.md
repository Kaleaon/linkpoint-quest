# M6 step 502 — stored-log secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–501 redacted the live login,
core login, crossing, region,
login-form, gaze, face, pose, keyboard,
IM, group and nearby-chat types. The
persisted forms still exposed their
text: a `StoredImLine` and a
`StoredGroupLine`
(`quest/xr/VrImGroupLogStore.kt`) — the
per-account on-device store's rows,
private conversation at rest — printed
the message text in their default
`toString`. Any log, status word or bug
report interpolating a stored row (or a
list of them, as the restore path holds)
leaked that text, even though the live
`ImLine` / `GroupLine` it restores into
stand redacted since steps 499–500.

## What landed

- `StoredImLine` overrides `toString`
  with the text standing `<redacted>`;
  peer id, peer name, sender name, own
  flag and timestamp stay.
- `StoredGroupLine` overrides
  `toString` with the text standing
  `<redacted>`; session / group /
  sender ids, group name, sender name,
  own flag and timestamp stay.
- The fields themselves are untouched,
  so the serialize / parse round trip
  and the restore path read the same
  values; the stored wire format does
  not change.
- Shell-owned file only, so no SEAM
  entry is owed.

## Verification

Harness section 556, 10 checks: both
words hide their text and stand
redacted with ids / names while the
values still reach their fields; both
serialize / parse round trips still
carry the real text; a list of stored
lines hides every text; both overrides
stand in source. No check claims a
message was read on a headset.

## Landing

Step landed Dec 18, 2026: remote
b9f906c5c96975a615a92ab42ff6ced33d68f5c2,
tree 2b9657fb32872ca2b9c1b7f177721ebd62fad99f
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 556 with one
unrelated connect timing flake
(connect failed re-enter reports the
crossing failure); second run passed
the harness (6643 total, section 556's
10 checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
