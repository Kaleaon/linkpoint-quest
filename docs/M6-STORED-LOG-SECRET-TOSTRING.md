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
